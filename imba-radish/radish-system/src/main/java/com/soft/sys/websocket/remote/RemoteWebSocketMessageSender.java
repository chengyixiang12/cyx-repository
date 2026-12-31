package com.soft.sys.websocket.remote;

import com.soft.common.constants.WebSocketConstant;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 下行消息远程门面：通过服务发现调用 radish-websocket，替代单体阶段的本地内存直发。
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class RemoteWebSocketMessageSender implements WebSocketMessageSender {

    private final RemoteWsClient remoteWsClient;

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
        remoteWsClient.postText(WebSocketConstant.INTERNAL_PATH_SEND_TO_DEVICE,
                uri -> uri.queryParam("userId", userId).queryParam("deviceType", deviceType),
                payload);
    }

    @Override
    public void sendToUser(Long userId, String payload) {
        remoteWsClient.postText(WebSocketConstant.INTERNAL_PATH_SEND_TO_USER,
                uri -> uri.queryParam("userId", userId),
                payload);
    }
}
