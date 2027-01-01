package com.soft.websocket;

import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.DeviceTypeEnum;
import com.soft.websocket.api.WebSocketHandshakeAuthenticator;
import com.soft.websocket.auth.WsIdentity;
import com.soft.websocket.auth.WsIdentityResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * WS 服务握手鉴权：实现 radish-websocket 的 {@link WebSocketHandshakeAuthenticator} SPI。
 *
 * <p>客户端握手经网关 {@code ws://} 路由代理到本服务，token 仍在查询参数里，
 * 由 {@link WsIdentityResolver} 从共享 Redis 解析 userId；内核只拿 attributes 里的
 * {@code WS_USER_ID} / {@code DEVICE_TYPE} 登记会话。本服务是唯一持有长连接的服务。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsHandshakeAuthenticator implements WebSocketHandshakeAuthenticator {

    private final WsIdentityResolver identityResolver;

    @Override
    public boolean authenticate(ServerHttpRequest request, Map<String, Object> attributes) {
        if (!(request instanceof ServletServerHttpRequest servletRequest)) {
            log.warn("request is not ServletServerHttpRequest type");
            return false;
        }

        String token = servletRequest.getServletRequest().getParameter(WebSocketConstant.AUTHORIZATION);
        WsIdentity identity = identityResolver.resolve(token);
        if (identity == null) {
            log.warn("websocket handshake token is expired or invalid");
            return false;
        }

        String deviceType = DeviceTypeEnum.normalize(
                servletRequest.getServletRequest().getParameter(WebSocketConstant.DEVICE_TYPE));
        attributes.put(WebSocketConstant.WEBSOCKET_USER, identity.username());
        attributes.put(WebSocketConstant.WS_USER_ID, identity.userId());
        attributes.put(WebSocketConstant.AUTHORIZATION, token);
        attributes.put(WebSocketConstant.DEVICE_TYPE, deviceType);
        return true;
    }
}
