package com.soft.common.http;

import lombok.RequiredArgsConstructor;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.http.client.support.HttpRequestWrapper;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;

/**
 * 服务发现拦截器：在请求发出前把 URL 中的服务名占位 host 替换为 Nacos 选出的实例地址。
 *
 * <p>契约接口的 baseUrl 写成 {@code http://<serviceName>/<basePath>}（合法占位），
 * 由本拦截器逐请求解析实例，因此 {@code RestClient} 与声明式代理都可以是单例，
 * 且实例上下线能即时生效，无需每次 clone builder。</p>
 *
 * <p>刻意不依赖 {@code lb://} 自动装配：当前 Spring Cloud 2025.1 依赖栈中
 * {@code BlockingLoadBalancerInterceptor} 只是接口、没有默认实现注册，
 * {@code DeferringLoadBalancerInterceptor} 拿不到 delegate；这里复用项目已验证的
 * {@link LoadBalancerClient}。</p>
 *
 * @author cyx
 */
@RequiredArgsConstructor
public class ServiceDiscoveryInterceptor implements ClientHttpRequestInterceptor {

    private final LoadBalancerClient loadBalancerClient;

    private final String serviceName;

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        ServiceInstance instance = loadBalancerClient.choose(serviceName);
        if (instance == null) {
            throw new IllegalStateException("未找到服务实例: " + serviceName);
        }
        URI uri = UriComponentsBuilder.fromUri(request.getURI())
                .scheme("http")
                .host(instance.getHost())
                .port(instance.getPort())
                .build(true)
                .toUri();
        HttpRequest wrapper = new HttpRequestWrapper(request) {
            @Override
            public URI getURI() {
                return uri;
            }
        };
        return execution.execute(wrapper, body);
    }
}
