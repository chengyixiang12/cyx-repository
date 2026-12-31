package com.soft.sys.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.BaseConstant;
import com.soft.common.enums.ResultEnum;
import com.soft.module.thirdapi.gaode.ThirdInterface;
import com.soft.sys.entity.SysDialogueDetails;
import com.soft.sys.enums.WebSocketOrderEnum;
import com.soft.sys.service.DialogueContextService;
import com.soft.sys.service.SysDialogueDetailsService;
import com.soft.sys.service.SysDialogueService;
import com.soft.websocket.api.WsUpstreamContext;
import com.soft.websocket.api.WsUpstreamHandler;
import com.soft.websocket.receive.ChatRequest;
import com.soft.websocket.send.ChatResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * AI 对话业务处理器（上行指令 {@code AI}）。
 *
 * <p>由 WS 连接服务转发至本服务执行，流式分片经 {@link WsUpstreamContext#send}
 * 定向回写到发起请求的连接；本处理器不接触 WebSocketSession。</p>
 *
 * @author cyx
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class AIHandler implements WsUpstreamHandler<String> {

    /**
     * 流式下发节流间隔(ms): 按token攒批后统一推送, 避免每个token一帧
     */
    private static final long FLUSH_INTERVAL_MS = 60;

    private final ChatClient.Builder chatClientBuilder;
    private final SysDialogueDetailsService sysDialogueDetailsService;
    private final SysDialogueService sysDialogueService;
    private final DialogueContextService dialogueContextService;
    private final ThirdInterface thirdInterface;

    @Override
    public void handle(WsUpstreamContext context, String message) {
        ChatRequest chatRecParam = JSON.parseObject(message, ChatRequest.class);
        Long userId = context.userId();

        // 问题入库
        SysDialogueDetails question = new SysDialogueDetails();
        question.setCreateBy(userId);
        question.setUpdateBy(userId);
        question.setContent(chatRecParam.getQuestion());
        question.setTag(BaseConstant.CHAT_TAG_USER);
        question.setParentId(chatRecParam.getDialogueId());
        sysDialogueDetailsService.save(question);

        // 首条提问自动把默认标题「新对话」替换为问题摘要，便于历史列表区分
        try {
            sysDialogueService.initTitleFromQuestion(chatRecParam.getDialogueId(), chatRecParam.getQuestion());
        } catch (Exception e) {
            log.warn("自动生成对话标题失败, dialogueId={}", chatRecParam.getDialogueId(), e);
        }

        // 刷新会话冗余统计（最后消息时间/摘要/条数），失败不影响正常问答
        try {
            sysDialogueService.recordMessage(chatRecParam.getDialogueId(), chatRecParam.getQuestion());
        } catch (Exception e) {
            log.warn("更新对话消息统计失败, dialogueId={}", chatRecParam.getDialogueId(), e);
        }

        ChatResponse chatSendParams = new ChatResponse();
        chatSendParams.setOrder(WebSocketOrderEnum.AI.toString());
        StringBuilder answerStr = new StringBuilder();
        // 下发缓冲: 攒批以降低 WS 帧频率, 完整内容仍在 answerStr 中用于落库
        StringBuilder sendBuffer = new StringBuilder();
        AtomicLong lastFlush = new AtomicLong(System.currentTimeMillis());

        chatClientBuilder.build()
                .prompt(dialogueContextService.buildSystemPrompt(chatRecParam.getDialogueId()))
                .tools(thirdInterface)
                .messages(dialogueContextService.buildMessages(chatRecParam.getDialogueId()))
                .stream()
                .content()
                .retry(10)
                .doOnNext(partialText -> {
                    if (partialText.isEmpty()) {
                        return;
                    }
                    answerStr.append(partialText);
                    sendBuffer.append(partialText);
                    long now = System.currentTimeMillis();
                    if (now - lastFlush.get() >= FLUSH_INTERVAL_MS) {
                        lastFlush.set(now);
                        sendChunk(context, chatSendParams, sendBuffer.toString());
                        sendBuffer.setLength(0);
                    }
                })
                .doOnError(error -> {
                    log.error("AI 流式响应异常: {}", error.getMessage(), error);
                    sendChunk(context, chatSendParams, ResultEnum.FAIL_NORMAL.getMessage());
                })
                .doOnComplete(() -> {
                    // 冲刷缓冲区中剩余的尾部内容, 保证回答完整送达
                    if (!sendBuffer.isEmpty()) {
                        sendChunk(context, chatSendParams, sendBuffer.toString());
                        sendBuffer.setLength(0);
                    }
                    saveAnswer(chatRecParam, userId, answerStr.toString());
                })
                .subscribe();
    }

    /**
     * 下发一个回答分片
     */
    private void sendChunk(WsUpstreamContext context, ChatResponse chatSendParams, String chunk) {
        if (chunk == null || chunk.isEmpty()) {
            return;
        }
        try {
            chatSendParams.setAnswer(chunk);
            context.send(chatSendParams.toJsonString());
        } catch (Exception e) {
            log.error("发送 AI 回答失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 流结束落库;出错时不落库
     */
    private void saveAnswer(ChatRequest chatRecParam, Long userId, String answer) {
        if (answer == null || answer.isEmpty()) {
            log.warn("AI 未生成回答内容,跳过保存, dialogueId={}", chatRecParam.getDialogueId());
            return;
        }
        SysDialogueDetails answerEntity = new SysDialogueDetails();
        answerEntity.setParentId(chatRecParam.getDialogueId());
        answerEntity.setContent(answer);
        answerEntity.setTag(BaseConstant.CHAT_TAG_AI);
        answerEntity.setCreateBy(userId);
        answerEntity.setUpdateBy(userId);
        sysDialogueDetailsService.save(answerEntity);
        try {
            sysDialogueService.recordMessage(chatRecParam.getDialogueId(), answer);
        } catch (Exception e) {
            log.warn("更新对话消息统计失败, dialogueId={}", chatRecParam.getDialogueId(), e);
        }
        // 回答落库后异步检查是否需要压缩历史上下文，不阻塞当前响应
        dialogueContextService.compressIfNeeded(chatRecParam.getDialogueId());
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.AI.toString();
    }
}
