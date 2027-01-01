package com.soft.websocket.forward;

import com.soft.sys.internal.SystemUpstreamApi;
import com.soft.websocket.api.WebSocketBusinessForwarder;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.send.WebSocketResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * 上行业务指令转发器：连接服务只处理内核指令，业务指令经声明式契约转发给 radish-system。
 *
 * <p>业务服务处理完成后，通过 {@code WebSocketMessageSender} 远程门面定向回写本服务的连接，
 * 连接服务不反向依赖任何业务模块。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsBusinessForwarder implements WebSocketBusinessForwarder {

    private final SystemUpstreamApi systemUpstreamApi;

    @Override
    public void forward(WsContext context, String payload) {
        if (context.userId() == null || context.deviceType() == null) {
            log.warn("业务指令转发缺少用户身份，已忽略");
            return;
        }
        try {
            systemUpstreamApi.forward(context.userId(), context.deviceType(), payload);
        } catch (Exception e) {
            log.error("转发上行业务指令失败: userId={}, deviceType={}", context.userId(), context.deviceType(), e);
            sendError(context, "业务服务暂不可用，请稍后再试");
        }
    }

    private void sendError(WsContext context, String msg) {
        WebSocketResponse response = new WebSocketResponse();
        response.setStatus(false);
        response.setMsg(msg);
        try {
            context.send(response.toJsonString());
        } catch (IOException e) {
            log.error("发送业务指令错误响应失败", e);
        }
    }
}
