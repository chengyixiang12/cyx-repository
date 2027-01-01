package com.soft;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * WebSocket 连接服务启动类（Servlet/Tomcat 栈）。
 *
 * <p>唯一持有 WebSocket 长连接的服务：客户端握手由 {@code radish-gateway} 的
 * {@code WebsocketRoutingFilter} 以 {@code ws://} 路由代理到本服务，本服务注册 {@code /ws} 端点。</p>
 *
 * <p>包扫描收窄到 {@code com.soft.ws} 与 {@code com.soft.websocket}（后者是本模块内的
 * 内核实现类，契约接口在 {@code radish-websocket-api}）：
 * <ul>
 *   <li>不扫 {@code com.soft.common} —— 其中 {@code HttpUtil} 是 {@code @Component} 且依赖
 *       WebClient（spring-webflux），本服务不引 webflux；</li>
 *   <li>不扫 {@code com.soft.sys} / {@code com.soft.gateway} —— 业务代码与网关代码均不进本服务。</li>
 * </ul></p>
 *
 * <p>{@code @EnableAsync} 由 {@code com.soft.websocket.config.AsyncConfig} 提供（虚拟线程执行器，
 * 供本模块 {@code SendPingAsync} 使用）；{@code @EnableScheduling} 供心跳调度
 * {@code WebSocketHeardHeatTimer} 使用。</p>
 *
 * @author cyx
 */
@SpringBootApplication(scanBasePackages = {"com.soft.ws", "com.soft.websocket"})
@EnableScheduling
@Slf4j
public class WebSocketApplication {

    public static void main(String[] args) {
        SpringApplication.run(WebSocketApplication.class, args);
        log.info("radish-ws started");
    }
}
