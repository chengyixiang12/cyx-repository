package com.soft.common.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.ssl.SslContext;
import io.netty.handler.ssl.SslContextBuilder;
import io.netty.handler.ssl.util.InsecureTrustManagerFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import javax.net.ssl.SSLException;
import java.time.Duration;

/**
 * 全局 {@link WebClient.Builder} 配置（连接池、超时、响应缓冲、SSL），供各模块
 * {@code HttpUtil} 调用外部第三方 HTTP API 使用；服务间调用走
 * {@code com.soft.common.http.HttpServiceClientFactory} 生成的声明式 RestClient 代理。
 *
 * <p>本类是 common 库中的 {@code @Configuration}，仅被扫描 {@code com.soft.common} 的服务装载；
 * 网关（响应式栈自带 WebClient.Builder 自动配置）与 WS 服务刻意不扫该包。</p>
 *
 * @auther cyx
 * @date 2024/11/4 14:01
 **/
@Configuration
@RequiredArgsConstructor
public class WebClientConfig {

    private final WebClientProperty webClientProperty;

    @Bean
    public WebClient.Builder webClient() throws SSLException {
        ConnectionProvider connectionProvider = ConnectionProvider.builder("radish-web-client-pool")
                .maxConnections(webClientProperty.getPool().getMaxConnection())
                .pendingAcquireTimeout(Duration.ofSeconds(webClientProperty.getPool().getPendingAcquireTimeout()))
                .maxIdleTime(Duration.ofSeconds(webClientProperty.getPool().getMaxIdleTime()))
                .maxLifeTime(Duration.ofSeconds(webClientProperty.getPool().getMaxLifeTime()))
                .evictInBackground(Duration.ofSeconds(webClientProperty.getPool().getEvictInBackground()))
                .build();
        SslContext sslContext = SslContextBuilder
                .forClient()
                .trustManager(InsecureTrustManagerFactory.INSTANCE) // 仅测试用：信任全部证书，生产需改为受信任 CA
                .build();
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .responseTimeout(Duration.ofSeconds(webClientProperty.getResponseTimeout()))
                .secure(spec -> spec.sslContext(sslContext))
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, webClientProperty.getConnectTimeout());
        // 手动 builder 不会应用 spring.codec 自动配置，需在此显式放大响应缓冲上限
        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer.defaultCodecs()
                        .maxInMemorySize(webClientProperty.getMaxInMemorySize() * 1024 * 1024))
                .build();
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .exchangeStrategies(strategies);
    }
}
