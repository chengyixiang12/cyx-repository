package com.soft.sys.core.conf;

import com.soft.common.api.WsInternalApi;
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
 * <p>与 {@link WebClientConfig} 的分工：后者只服务于 {@code HttpUtil} 的外部第三方
 * HTTP 调用，不再承担模块间调用。</p>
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
