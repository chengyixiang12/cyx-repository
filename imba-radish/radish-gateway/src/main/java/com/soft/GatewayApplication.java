package com.soft;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 微服务网关启动类（Spring Cloud Gateway Server WebFlux，Netty 响应式栈）。
 *
 * <p>Spring Cloud 的自动配置由 {@code spring-cloud-starter-gateway-server-webflux} 通过
 * {@code AutoConfiguration.imports} 导入，无需额外注解；路由由
 * {@code spring.cloud.gateway.server.webflux.routes} 配置驱动。</p>
 *
 * <p>包扫描刻意收窄到 {@code com.soft.gateway}：
 * <ul>
 *   <li>不扫 {@code com.soft.common} —— 其中的 {@code HttpUtil} 是 {@code @Component} 且依赖
 *       WebClient，扫到会与网关的响应式栈产生多余 Bean；common 的 R / 常量 / 枚举按类直接引用即可；</li>
 *   <li>不扫 {@code com.soft.sys} / {@code com.soft.websocket} —— 业务代码与 Servlet 栈的
 *       WebSocket 内核都不进网关。</li>
 * </ul></p>
 *
 * <p>{@code /ws} 握手由 {@code WebsocketRoutingFilter} 以 {@code ws://} 代理到独立的
 * {@code radish-ws} 服务，网关自身不持有任何长连接与会话。</p>
 *
 * @author cyx
 */
@SpringBootApplication(scanBasePackages = {"com.soft.gateway"})
@Slf4j
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
        log.info("radish-gateway started");
    }
}
