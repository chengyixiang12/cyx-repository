package com.soft.sys.websocket.remote;

import com.soft.websocket.internal.WsInternalApi;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 下行消息远程门面：通过声明式契约调用 radish-websocket，替代单体阶段的本地内存直发。
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class RemoteWebSocketMessageSender implements WebSocketMessageSender {

    private final WsInternalApi wsInternalApi;

    @Override
    public void send(WsContext context, String payload) {
        // system 不持有 WebSocketSession；按 userId + deviceType 走远程下发
        if (context == null || context.userId() == null) {
            return;
        }
        sendToDevice(context.userId(), context.deviceType(), payload);
    }

    @Override
    public void sendToDevice(Long userId, String deviceType, String payload) {
        RemoteWsFallback.run("/sendToDevice",
                () -> wsInternalApi.sendToDevice(userId, deviceType, payload));
    }

    @Override
    public void sendToUser(Long userId, String payload) {
        RemoteWsFallback.run("/sendToUser",
                () -> wsInternalApi.sendToUser(userId, payload));
    }
}
