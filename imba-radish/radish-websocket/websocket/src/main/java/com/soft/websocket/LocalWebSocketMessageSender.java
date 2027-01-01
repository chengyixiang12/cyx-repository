package com.soft.websocket;

import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * 连接服务侧的本地下发实现：直接向本进程内存会话表发帧。
 *
 * <p>本服务是唯一持有 {@link WebSocketSessionManager} 的进程，因此由它提供
 * {@link WebSocketMessageSender} 的本地实现，把 {@code /internal/ws/**} 的远程下发请求
 * 落到实际连接上；业务服务侧则由 {@code RemoteWebSocketMessageSender} 提供远程实现。
 * 与内核其它 SPI 一致，实现放在使用方模块，契约接口来自 {@code radish-websocket-api}。</p>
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
