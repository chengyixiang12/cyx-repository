package com.soft;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * business 业务服务启动类（Servlet/Tomcat 栈）。
 *
 * <p>包扫描 {@code com.soft.module}（本模块业务代码，如高德天气 {@code ThirdInterface}、
 * {@code TestController}）与 {@code com.soft.common}（{@code GlobalExceptionHandler}、
 * {@code HttpUtil}、{@code WebClientConfig} 等公共组件）。因 common 的 WebClient 相关依赖为
 * optional，本模块显式引入 spring-webflux / reactor-netty-http / hutool-cache，
 * 使 {@code web-client.*} 对 {@code HttpUtil} 生效。</p>
 *
 * <p>{@code common-security} 通过 {@code AutoConfiguration.imports} 自动装配，
 * 无需把 {@code com.soft.security} 加入扫描范围；不扫 {@code com.soft.sys} / {@code com.soft.websocket}，
 * 避免把 system 业务代码与 WS 内核实现带进本服务。</p>
 *
 * @author cyx
 */
@SpringBootApplication(scanBasePackages = {"com.soft.module", "com.soft.common"})
@EnableScheduling
@Slf4j
public class BusinessApplication {

    public static void main(String[] args) {
        SpringApplication.run(BusinessApplication.class, args);
        log.info("radish-business started");
    }
}
