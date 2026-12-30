package com.soft.websocket.service;

import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * 单体阶段的本地下发实现：直接向内存会话发帧。
 *
 * @author cyx
 */
@Slf4j
@Component
public class LocalWebSocketMessageSender implements WebSocketMessageSender {

    @Override
    public void send(WsContext context, String payload) {
        if (context == null || !context.isOpen()) {
            return;
        }
        try {
            context.send(payload);
        } catch (IOException e) {
            log.error("WebSocket 消息下发失败", e);
        }
    }

    @Override
    public void sendToDevice(Long userId, String deviceType, String payload) {
        WebSocketSession session = WebSocketSessionManager.getSession(userId, deviceType);
        if (session != null && session.isOpen()) {
            send(WsContext.of(session), payload);
        }
    }

    @Override
    public void sendToUser(Long userId, String payload) {
        for (WebSocketSession session : WebSocketSessionManager.getSessions(userId)) {
            if (session != null && session.isOpen()) {
                send(WsContext.of(session), payload);
            }
        }
    }
}
