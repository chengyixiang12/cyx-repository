package com.soft.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.send.PingResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * 心跳发起处理类
 * @author cyx
 * @date 2026-06-18
 */
@Component
@Slf4j
public class PingHandler implements WebSocketConcreteHandler<String> {

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        WebSocketSession session = context.session();
        PingResponse pingSendParams = new PingResponse();
        pingSendParams.setOrder(WebSocketOrderEnum.PING.getCode());
        pingSendParams.setMsg(message.getPayload());
        session.sendMessage(new TextMessage(JSON.toJSONString(pingSendParams)));
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.PING.getCode();
    }
}
