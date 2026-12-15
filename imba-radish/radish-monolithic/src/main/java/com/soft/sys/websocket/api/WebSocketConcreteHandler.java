package com.soft.sys.websocket.api;

import com.soft.sys.enums.WebSocketOrderEnum;
import org.springframework.web.socket.AbstractWebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;

/**
 * @auther cyx
 *  websocket具体业务接口
 * @date 2024/11/22 0:14
 **/
public interface WebSocketConcreteHandler<T> {

    void handle(WebSocketSession session, AbstractWebSocketMessage<T> message) throws IOException;

    WebSocketOrderEnum getOrder();
}
