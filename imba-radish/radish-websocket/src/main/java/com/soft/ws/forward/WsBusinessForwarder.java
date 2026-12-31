package com.soft.ws.forward;

import com.soft.common.constants.WebSocketConstant;
import com.soft.websocket.api.WebSocketBusinessForwarder;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.send.WebSocketResponse;
import com.soft.ws.constant.WsConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.Duration;

/**
 * 上行业务指令转发器：连接服务只处理内核指令，业务指令经服务发现转发给 radish-system。
 *
 * <p>业务服务处理完成后，通过 {@code WebSocketMessageSender} 远程门面定向回写本服务的连接，
 * 连接服务不反向依赖任何业务模块。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsBusinessForwarder implements WebSocketBusinessForwarder {

    private final LoadBalancerClient loadBalancerClient;

    private final RestClient restClient = createRestClient();

    @Override
    public void forward(WsContext context, String payload) {
        if (context.userId() == null || context.deviceType() == null) {
            log.warn("业务指令转发缺少用户身份，已忽略");
            return;
        }
        try {
            ServiceInstance instance = loadBalancerClient.choose(WebSocketConstant.SYSTEM_SERVICE_NAME);
            if (instance == null) {
                throw new IllegalStateException("未找到业务服务实例: " + WebSocketConstant.SYSTEM_SERVICE_NAME);
            }
            String baseUrl = "http://" + instance.getHost() + ":" + instance.getPort()
                    + WebSocketConstant.INTERNAL_BASE_PATH + WebSocketConstant.INTERNAL_PATH_UPSTREAM;
            String uri = UriComponentsBuilder.fromUriString(baseUrl)
                    .queryParam("userId", context.userId())
                    .queryParam("deviceType", context.deviceType())
                    .encode()
                    .toUriString();
            restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception e) {
            log.error("转发上行业务指令失败: userId={}, deviceType={}", context.userId(), context.deviceType(), e);
            sendError(context, WsConstant.UPSTREAM_UNAVAILABLE_MSG);
        }
    }

    private void sendError(WsContext context, String msg) {
        WebSocketResponse response = new WebSocketResponse();
        response.setStatus(false);
        response.setMsg(msg);
        try {
            context.send(response.toJsonString());
        } catch (IOException e) {
            log.error("发送业务指令错误响应失败", e);
        }
    }

    private static RestClient createRestClient() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(3));
        factory.setReadTimeout(Duration.ofSeconds(10));
        return RestClient.builder().requestFactory(factory).build();
    }
}
