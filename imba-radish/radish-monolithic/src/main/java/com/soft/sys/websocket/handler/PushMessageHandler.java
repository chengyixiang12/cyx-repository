package com.soft.sys.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.soft.sys.enums.WebSocketOrderEnum;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.receive.PushMessageRequest;
import com.soft.websocket.send.PushMessageResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;

import java.io.IOException;

/**
 * 推送消息处理器：通过下行门面投递，不直接接触会话管理器。
 *
 * @auther cyx
 * @date 2024/11/22 10:01
 **/
@Component
@Slf4j
@RequiredArgsConstructor
public class PushMessageHandler implements WebSocketConcreteHandler<String> {

    private final WebSocketMessageSender webSocketMessageSender;

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        PushMessageRequest pushMessageRecParam = JSON.parseObject(message.getPayload(), PushMessageRequest.class);
        JSONArray receivers = pushMessageRecParam.getReceivers();
        PushMessageResponse pushMessageSendParams = new PushMessageResponse();
        pushMessageSendParams.setMsg(pushMessageRecParam.getMessage());
        pushMessageSendParams.setOrder(pushMessageRecParam.getOrder());
        String payload = pushMessageSendParams.toJsonString();
        for (int i = 0; i < receivers.size(); i++) {
            // 推送给该用户所有在线设备（web / app / mini-program）
            webSocketMessageSender.sendToUser(receivers.getLong(i), payload);
        }
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.PUSH_MESSAGE.toString();
    }
}
