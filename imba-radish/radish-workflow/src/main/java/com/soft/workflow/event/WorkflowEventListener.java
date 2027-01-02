package com.soft.workflow.event;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.send.WorkflowNotifyResponse;
import com.soft.workflow.model.dto.WorkflowEventDTO;
import com.soft.workflow.properties.WorkflowProperty;
import com.soft.workflow.spi.WorkflowEmailSender;
import com.soft.workflow.spi.WorkflowUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 工作流通知监听器：流程事件 → WebSocket 推送 + 邮件通知，异步消费。
 *
 * <p>用户邮箱经 {@link WorkflowUserProvider} 获取，邮件经 {@link WorkflowEmailSender}
 * 发出（依赖倒置），WebSocket 下发走 {@code websocket-api} 的 {@link WebSocketMessageSender}
 * 门面，工作流模块不依赖宿主 system 的业务实现。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WorkflowEventListener {

    private final WorkflowUserProvider workflowUserProvider;

    private final WorkflowEmailSender workflowEmailSender;

    private final WorkflowProperty workflowProperty;

    private final WebSocketMessageSender webSocketMessageSender;

    /**
     * 工作流事件通知
     */
    @Async
    @EventListener
    public void onWorkflowEvent(WorkflowEventDTO event) {
        try {
            pushWebSocket(event);
        } catch (Exception e) {
            log.error("工作流WebSocket推送失败, receiverId={}", event.getReceiverId(), e);
        }
        try {
            sendEmail(event);
        } catch (Exception e) {
            log.error("工作流邮件发送失败, receiverId={}", event.getReceiverId(), e);
        }
    }

    /**
     * 给接收人所有在线设备推送工作流通知（不依赖会话请求）
     */
    private void pushWebSocket(WorkflowEventDTO event) {
        WorkflowNotifyResponse response = new WorkflowNotifyResponse();
        response.setStatus(true);
        response.setOrder(WebSocketOrderEnum.WORKFLOW_NOTIFY.getCode());
        response.setMsg(event.getTitle());
        response.setDetail(event.getDetail());
        Optional.ofNullable(event.getInstanceId()).ifPresent(id -> response.setInstanceId(String.valueOf(id)));
        Optional.ofNullable(event.getTaskId()).ifPresent(id -> response.setTaskId(String.valueOf(id)));
        webSocketMessageSender.sendToUser(event.getReceiverId(), JSON.toJSONString(response));
    }

    /**
     * 发送工作流通知邮件
     */
    private void sendEmail(WorkflowEventDTO event) {
        if (!Boolean.TRUE.equals(workflowProperty.getEmailEnable())) {
            return;
        }
        String email = workflowUserProvider.findUser(event.getReceiverId())
                .map(user -> user.email())
                .orElse(null);
        if (StringUtils.isBlank(email)) {
            log.debug("接收人 {} 不存在或未配置邮箱，跳过邮件通知", event.getReceiverId());
            return;
        }
        String topic = StringUtils.defaultIfBlank(workflowProperty.getTopic(), "工作流通知");
        String content = "<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\"><title>工作流通知</title><style>body {background-color: #f9f9f9;margin: 0;padding: 0;font-family: Arial, sans-serif;color: #333;}.email-container {max-width: 600px;margin: 50px auto;background-color: #ffffff;padding: 20px;border-radius: 8px;box-shadow: 0 4px 6px rgba(0, 0, 0, 0.1);text-align: center;}.email-header {font-size: 18px;font-weight: bold;margin-bottom: 20px;}.email-content p {font-size: 16px;line-height: 1.6;margin: 10px 0;} .email-footer{font-size: 12px;color: #999;margin-top: 20px;}</style></head><body><div class=\"email-container\"><div class=\"email-header\">"
                + event.getTitle()
                + "</div><div class=\"email-content\"><p>尊敬的用户您好！</p><p>"
                + event.getDetail()
                + "</p><p>请登录系统查看详情。</p><p>感谢您的使用！</p></div><div class=\"email-footer\">此邮件由系统自动发送，请勿回复。</div></div></body></html>";
        workflowEmailSender.sendEmail(email, topic, content);
    }
}
