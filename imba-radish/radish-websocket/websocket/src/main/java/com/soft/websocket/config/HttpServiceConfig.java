package com.soft.websocket.config;

import com.soft.sys.internal.SystemUpstreamApi;
import com.soft.common.http.HttpServiceClientFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 服务间声明式 HTTP 客户端装配：上行指令转发到 {@code radish-system}。
 *
 * @author cyx
 */
@Configuration
public class HttpServiceConfig {

    @Bean
    public SystemUpstreamApi systemUpstreamApi(LoadBalancerClient loadBalancerClient) {
        return HttpServiceClientFactory.create(SystemUpstreamApi.class, loadBalancerClient,
                "radish-system", "/internal/ws");
    }
}
