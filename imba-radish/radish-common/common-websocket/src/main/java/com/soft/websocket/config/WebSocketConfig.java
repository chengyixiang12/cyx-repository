package com.soft.websocket.config;

import com.soft.common.constants.WebSocketConstant;
import com.soft.websocket.api.WebSocketBusinessForwarder;
import com.soft.websocket.api.WebSocketHandshakeAuthenticator;
import com.soft.websocket.decorator.CustomWebSocketHandlerDecorator;
import com.soft.websocket.handler.WebSocketHandler;
import com.soft.websocket.interceptor.WebSocketHandshakeInterceptor;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

import java.util.List;

/**
 * WebSocket 端点装配：注册处理器、拦截器与跨域策略。
 *
 * <p>握手鉴权通过 {@link WebSocketHandshakeAuthenticator} SPI 注入，内核不依赖
 * Spring Security 与业务用户体系。使用方引入本库后需提供一个 SPI 实现 Bean。</p>
 *
 * <p>只有 WS 连接服务（{@code radish-websocket}）应开启 {@code /ws} 端点：
 * 必须显式配置 {@code websocket.gateway.enabled=true} 才会装配，其他引入本库的服务
 * 默认不注册端点，避免各自持有长连接与静态会话表。</p>
 *
 * @author cyx
 * @date 2024-11-21
 */
@Configuration
@EnableWebSocket
@ConditionalOnProperty(prefix = "websocket.gateway", name = "enabled", havingValue = "true", matchIfMissing = false)
@RequiredArgsConstructor
public class WebSocketConfig implements WebSocketConfigurer {

    private final WebSocketHandshakeAuthenticator webSocketHandshakeAuthenticator;
    private final RedisTemplate<String, Object> redisTemplate;
    private final WebSocketProperty webSocketProperty;
    private final ObjectProvider<WebSocketBusinessForwarder> businessForwarderProvider;

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        List<String> allowedOrigins = webSocketProperty.getAllowedOrigins();
        // 配置中心不可达或允许来源未配置时兜底，避免 getAllowedOrigins().toArray() 直接 NPE 阻断启动
        if (allowedOrigins == null || allowedOrigins.isEmpty()) {
            allowedOrigins = List.of(WebSocketConstant.DEFAULT_ALLOWED_ORIGIN);
        }
        registry.addHandler(
                        new CustomWebSocketHandlerDecorator(
                                new WebSocketHandler(webSocketProperty, businessForwarderProvider.getIfAvailable()),
                                redisTemplate),
                        "/ws")
                .addInterceptors(new WebSocketHandshakeInterceptor(webSocketHandshakeAuthenticator))
                .setAllowedOrigins(allowedOrigins.toArray(String[]::new));
    }
}
