package com.soft.websocket.config;

import com.soft.websocket.api.WebSocketHandshakeAuthenticator;
import com.soft.websocket.decorator.CustomWebSocketHandlerDecorator;
import com.soft.websocket.handler.WebSocketHandler;
import com.soft.websocket.interceptor.WebSocketHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * WebSocket 端点装配：注册处理器、拦截器与跨域策略。
 *
 * <p>握手鉴权通过 {@link WebSocketHandshakeAuthenticator} SPI 注入，内核不依赖
 * Spring Security 与业务用户体系。使用方引入本库后需提供一个 SPI 实现 Bean。</p>
 *
 * @author cyx
 * @date 2024-11-21
 */
@Configuration
@EnableWebSocket
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebSocketHandshakeAuthenticator webSocketHandshakeAuthenticator;
    private final RedisTemplate<String, Object> redisTemplate;
    private final WebSocketProperty webSocketProperty;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(
                        new CustomWebSocketHandlerDecorator(new WebSocketHandler(webSocketProperty), redisTemplate),
                        "/ws")
                .addInterceptors(new WebSocketHandshakeInterceptor(webSocketHandshakeAuthenticator))
                .setAllowedOrigins(webSocketProperty.getAllowedOrigins().toArray(String[]::new));
    }
}
