package com.soft.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.config.WebSocketProperty;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WebSocketConcreteHolder;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.receive.AbstractWebSocketRequest;
import com.soft.websocket.receive.WebSocketRequest;
import com.soft.websocket.send.WebSocketResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.nio.ByteBuffer;

/**
 * 上行消息路由器：按 order 从注册表取处理器，不感知任何业务指令枚举。
 *
 * @auther cyx
 * @date 2024/11/21 19:46
 **/
@Slf4j
public class WebSocketHandler extends AbstractWebSocketHandler {

    private final WebSocketProperty webSocketProperty;

    public WebSocketHandler(WebSocketProperty webSocketProperty) {
        this.webSocketProperty = webSocketProperty;
    }

    @Override
    protected void handleTextMessage(@NonNull WebSocketSession session, TextMessage message) throws Exception {
        // 获取消息体
        String payload = message.getPayload();
        AbstractWebSocketRequest abstractRecParam = JSON.parseObject(payload, WebSocketRequest.class);
        String order = abstractRecParam.getOrder();
        if (StringUtils.isBlank(order)) {
            WebSocketResponse sendParams = new WebSocketResponse();
            sendParams.setStatus(false);
            sendParams.setMsg("websocket连接异常，指令为空");
            log.warn("websocket连接异常，指令为空");
            session.sendMessage(new TextMessage(sendParams.toJsonString()));
            return;
        }

        // 注册表即指令白名单：未注册的指令（含仅服务端下发的 FORCE_OFFLINE 等）一律拒绝
        @SuppressWarnings("unchecked")
        WebSocketConcreteHandler<String> webSocketConcreteHandler =
                (WebSocketConcreteHandler<String>) WebSocketConcreteHolder.getConcreteHandler(order);
        if (webSocketConcreteHandler == null) {
            WebSocketResponse sendParams = new WebSocketResponse();
            sendParams.setStatus(false);
            sendParams.setMsg("无效的指令");
            log.warn("指令 {} 未注册处理器, 已拒绝", order);
            session.sendMessage(new TextMessage(sendParams.toJsonString()));
            return;
        }
        webSocketConcreteHandler.handle(WsContext.of(session), message);
    }

    @Override
    protected void handleBinaryMessage(@NonNull WebSocketSession session, @NonNull BinaryMessage message) {
        String binaryOrder = webSocketProperty.getBinaryOrder();
        if (StringUtils.isBlank(binaryOrder)) {
            log.warn("未配置 websocket.binary-order，忽略二进制帧");
            return;
        }
        @SuppressWarnings("unchecked")
        WebSocketConcreteHandler<ByteBuffer> webSocketConcreteHandler =
                (WebSocketConcreteHandler<ByteBuffer>) WebSocketConcreteHolder.getConcreteHandler(binaryOrder);
        if (webSocketConcreteHandler == null) {
            log.warn("二进制指令 {} 未注册处理器, 已拒绝", binaryOrder);
            return;
        }
        try {
            log.info("received file, start process...");
            webSocketConcreteHandler.handle(WsContext.of(session), message);
        } catch (IOException e) {
            log.error(e.getMessage(), e);
        }
    }
}
