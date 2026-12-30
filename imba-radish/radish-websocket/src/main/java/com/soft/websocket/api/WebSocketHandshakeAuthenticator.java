package com.soft.websocket.api;

import org.springframework.http.server.ServerHttpRequest;

import java.util.Map;

/**
 * 握手鉴权 SPI。
 *
 * <p>内核只负责注册端点与分发消息，不感知 Spring Security、业务 UserDTO 与 token 体系。
 * 使用方（单体 / 未来的 WS 网关服务）提供本接口的实现并声明为 Spring Bean，
 * 由 {@code WebSocketConfig} 注入到握手拦截器中。</p>
 *
 * <p>实现方鉴权通过后，须向 attributes 写入内核所需属性：
 * {@code WebSocketConstant.WS_USER_ID}（Long）、{@code WebSocketConstant.DEVICE_TYPE}，
 * 以及供业务侧使用的 {@code WebSocketConstant.WEBSOCKET_USER}、{@code WebSocketConstant.AUTHORIZATION}。</p>
 *
 * @author cyx
 */
public interface WebSocketHandshakeAuthenticator {

    /**
     * @return true 放行握手，false 拒绝
     */
    boolean authenticate(ServerHttpRequest request, Map<String, Object> attributes);
}
