package com.soft.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.api.WebSocketBusinessForwarder;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WebSocketConcreteHolder;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.properties.WebSocketProperty;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.enums.WebSocketOrderScope;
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
 * 上行消息路由器：按 {@link WebSocketOrderEnum} 的层级与归属模块路由，
 * 内核指令走本地处理器，业务指令转发到归属业务服务（需在
 * {@code websocket.business-orders} 白名单内），其余一律拒绝。
 *
 * @auther cyx
 * @date 2024/11/21 19:46
 **/
@Slf4j
public class WebSocketHandler extends AbstractWebSocketHandler {

    private final WebSocketProperty webSocketProperty;
    private final WebSocketBusinessForwarder businessForwarder;

    public WebSocketHandler(WebSocketProperty webSocketProperty,
                            WebSocketBusinessForwarder businessForwarder) {
        this.webSocketProperty = webSocketProperty;
        this.businessForwarder = businessForwarder;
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
            session.sendMessage(new TextMessage(JSON.toJSONString(sendParams)));
            return;
        }

        WebSocketOrderEnum orderEnum = WebSocketOrderEnum.fromCode(order).orElse(null);
        if (orderEnum == null) {
            reject(session, order, "未定义的指令");
            return;
        }

        WsContext context = WsContext.of(session);

        // 1) 内核指令：连接服务本地处理器（心跳、强制下线下发等）
        if (orderEnum.getScope() == WebSocketOrderScope.KERNEL) {
            @SuppressWarnings("unchecked")
            WebSocketConcreteHandler<String> webSocketConcreteHandler =
                    (WebSocketConcreteHandler<String>) WebSocketConcreteHolder.getConcreteHandler(order);
            if (webSocketConcreteHandler == null) {
                reject(session, order, "未注册的内核指令");
                return;
            }
            webSocketConcreteHandler.handle(context, message);
            return;
        }

        // 2) 业务指令：仅服务端下发的指令（如 WORKFLOW_NOTIFY）不允许客户端上行
        if (!orderEnum.isClientUpstream()) {
            reject(session, order, "该指令仅服务端下发");
            return;
        }

        // 3) 白名单内的业务指令按归属模块转发给业务服务处理，连接服务不承载业务逻辑
        if (businessForwarder != null && webSocketProperty.isBusinessOrder(order)) {
            businessForwarder.forward(context, order, payload);
            return;
        }

        // 4) 其余未放行的指令一律拒绝
        reject(session, order, "无效的指令");
    }

    private void reject(WebSocketSession session, String order, String msg) throws IOException {
        WebSocketResponse sendParams = new WebSocketResponse();
        sendParams.setStatus(false);
        sendParams.setMsg(msg);
        log.warn("指令 {} 被拒绝: {}", order, msg);
        session.sendMessage(new TextMessage(JSON.toJSONString(sendParams)));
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
