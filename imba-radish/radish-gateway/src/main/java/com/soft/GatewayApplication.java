package com.soft;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 微服务网关启动类（Spring Cloud Gateway Server WebFlux，Netty 响应式栈）。
 *
 * <p>Spring Cloud 的自动配置由 {@code spring-cloud-starter-gateway-server-webflux} 通过
 * {@code AutoConfiguration.imports} 导入，无需额外注解；路由由
 * {@code spring.cloud.gateway.server.webflux.routes} 配置驱动。</p>
 *
 * <p>包扫描刻意收窄到 {@code com.soft.gateway}：
 * <ul>
 *   <li>不扫 {@code com.soft.common} —— 网关只需要 common 的 R / 常量 / 枚举 / 工具类，
 *       按类直接引用即可；common 中的 {@code WebClientConfig} / {@code GlobalExceptionHandler}
 *       是 Servlet 业务服务的组件，不进响应式网关（网关自带 WebClient.Builder 自动配置）；</li>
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
@EnableScheduling
@Slf4j
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
        log.info("radish-gateway started");
    }
}
