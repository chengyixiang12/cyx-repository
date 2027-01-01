package com.soft.sys.core.conf;

import com.soft.websocket.internal.WsInternalApi;
import com.soft.common.http.HttpServiceClientFactory;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 服务间声明式 HTTP 客户端装配。
 *
 * <p>{@link WsInternalApi} 是基于 {@code @HttpExchange} 的契约接口，由
 * {@link HttpServiceClientFactory} 生成单例代理；服务实例经
 * {@code ServiceDiscoveryInterceptor} 逐请求从 Nacos 解析。</p>
 *
 * <p>与 common 的 {@code WebClientConfig} 分工：后者提供全局 {@code WebClient.Builder}，
 * 面向外部第三方 HTTP 调用（{@code HttpUtil}），不承担模块间调用。</p>
 *
 * @author cyx
 */
@Configuration
public class HttpServiceConfig {

    @Bean
    public WsInternalApi wsInternalApi(LoadBalancerClient loadBalancerClient) {
        return HttpServiceClientFactory.create(WsInternalApi.class, loadBalancerClient,
                "radish-websocket", "/internal/ws");
    }
}
