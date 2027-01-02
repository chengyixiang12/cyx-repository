package com.soft.websocket.forward;

import com.alibaba.fastjson2.JSON;
import com.soft.common.http.HttpServiceClientFactory;
import com.soft.websocket.api.WebSocketBusinessForwarder;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.properties.WebSocketProperty;
import com.soft.websocket.enums.WebSocketModule;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.internal.WsUpstreamApi;
import com.soft.websocket.send.WebSocketResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 上行业务指令通用转发器：按 {@link WebSocketOrderEnum} 的归属模块解析目标服务名
 * （默认取 {@link WebSocketModule#getDefaultServiceName()}，可在 Nacos
 * {@code websocket.module-services} 覆盖），再经声明式契约
 * {@link WsUpstreamApi} 转发到目标服务的 {@code POST /internal/ws/upstream}。
 *
 * <p>连接服务不再依赖任何业务服务的 api 契约：新增业务模块只需在枚举登记归属模块、
 * 在 Nacos 配置服务名映射并实现 {@code WsUpstreamHandler} 即可。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WsBusinessForwarder implements WebSocketBusinessForwarder {

    private final WebSocketProperty webSocketProperty;
    private final LoadBalancerClient loadBalancerClient;

    /**
     * 按服务名缓存的声明式代理（单例 RestClient + 逐请求服务发现）
     */
    private final Map<String, WsUpstreamApi> clients = new ConcurrentHashMap<>();

    @Override
    public void forward(WsContext context, String order, String payload) {
        if (context.userId() == null || context.deviceType() == null) {
            log.warn("业务指令转发缺少用户身份，已忽略: order={}", order);
            return;
        }
        WebSocketOrderEnum orderEnum = WebSocketOrderEnum.fromCode(order).orElse(null);
        if (orderEnum == null || !orderEnum.isBusiness() || orderEnum.getModule() == null) {
            log.warn("业务指令 {} 未定义归属模块，无法转发", order);
            sendError(context, "无效的指令");
            return;
        }
        String serviceName = webSocketProperty.resolveServiceName(orderEnum.getModule());
        WsUpstreamApi upstreamApi = clients.computeIfAbsent(serviceName,
                name -> HttpServiceClientFactory.create(WsUpstreamApi.class, loadBalancerClient, name, "/internal/ws"));
        try {
            upstreamApi.forward(context.userId(), context.deviceType(), payload);
        } catch (Exception e) {
            log.error("转发上行业务指令失败: order={}, service={}, userId={}, deviceType={}",
                    order, serviceName, context.userId(), context.deviceType(), e);
            sendError(context, "业务服务暂不可用，请稍后再试");
        }
    }

    private void sendError(WsContext context, String msg) {
        WebSocketResponse response = new WebSocketResponse();
        response.setStatus(false);
        response.setMsg(msg);
        try {
            context.send(JSON.toJSONString(response));
        } catch (IOException e) {
            log.error("发送业务指令错误响应失败", e);
        }
    }
}
