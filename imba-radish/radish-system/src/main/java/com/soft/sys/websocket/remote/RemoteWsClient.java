package com.soft.sys.websocket.remote;

import com.soft.common.constants.WebSocketConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;

import java.util.function.Function;

/**
 * 调用 radish-websocket 内部接口的统一客户端。
 *
 * <p>system 的 {@code WebClient.Builder} 为手动构建 Bean，不自动支持 {@code lb://} scheme，
 * 故显式通过 {@link LoadBalancerClient} 从 Nacos 解析实例地址后再发请求。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RemoteWsClient {

    private final WebClient.Builder webClientBuilder;

    private final LoadBalancerClient loadBalancerClient;

    public void postText(String path, Function<UriBuilder, UriBuilder> query, String payload) {
        try {
            client().post()
                    .uri(uri -> query.apply(uri.path(path)).build())
                    .contentType(MediaType.TEXT_PLAIN)
                    .bodyValue(payload)
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (Exception e) {
            log.error("调用 WS 服务内部接口失败: path={}", path, e);
        }
    }

    public void post(String path, Function<UriBuilder, UriBuilder> query) {
        try {
            client().post()
                    .uri(uri -> query.apply(uri.path(path)).build())
                    .retrieve()
                    .toBodilessEntity()
                    .block();
        } catch (Exception e) {
            log.error("调用 WS 服务内部接口失败: path={}", path, e);
        }
    }

    public <T> T get(String path, Function<UriBuilder, UriBuilder> query,
                     ParameterizedTypeReference<T> responseType) {
        try {
            return client().get()
                    .uri(uri -> query.apply(uri.path(path)).build())
                    .retrieve()
                    .bodyToMono(responseType)
                    .block();
        } catch (Exception e) {
            log.error("调用 WS 服务内部接口失败: path={}", path, e);
            return null;
        }
    }

    private WebClient client() {
        ServiceInstance instance = loadBalancerClient.choose(WebSocketConstant.WS_SERVICE_NAME);
        if (instance == null) {
            throw new IllegalStateException("未找到 WS 服务实例: " + WebSocketConstant.WS_SERVICE_NAME);
        }
        String baseUrl = "http://" + instance.getHost() + ":" + instance.getPort()
                + WebSocketConstant.INTERNAL_BASE_PATH;
        return webClientBuilder.clone().baseUrl(baseUrl).build();
    }
}
