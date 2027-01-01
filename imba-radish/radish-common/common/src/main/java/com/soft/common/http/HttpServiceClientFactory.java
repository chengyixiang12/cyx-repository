package com.soft.common.http;

import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.time.Duration;

/**
 * 声明式 HTTP 接口代理工厂：把 {@code @HttpExchange} 契约接口绑定到带服务发现的
 * 单例 {@link RestClient}。
 *
 * <p>生成的代理可直接作为 Bean 注入业务代码，替代手写 {@code LoadBalancerClient.choose()}
 * + 拼 URL + 每次 clone builder 的样板。</p>
 *
 * @author cyx
 */
public final class HttpServiceClientFactory {

    private HttpServiceClientFactory() {
    }

    /**
     * @param apiType       契约接口类型
     * @param loadBalancerClient 服务发现客户端
     * @param serviceName   目标服务名（同时作为 baseUrl 的占位 host）
     * @param basePath      内部端点基础路径，如 {@code /internal/ws}
     */
    public static <T> T create(Class<T> apiType, LoadBalancerClient loadBalancerClient,
                               String serviceName, String basePath) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));

        RestClient restClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("http://" + serviceName + basePath)
                .requestInterceptor(new ServiceDiscoveryInterceptor(loadBalancerClient, serviceName))
                .build();

        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(apiType);
    }
}
