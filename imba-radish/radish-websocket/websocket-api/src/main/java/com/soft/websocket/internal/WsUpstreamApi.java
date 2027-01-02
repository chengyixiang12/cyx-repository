package com.soft.websocket.internal;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.PostExchange;

/**
 * 业务服务上行业务指令的统一内部端点契约（框架约定）。
 *
 * <p>所有承接 WebSocket 业务指令的服务（当前 radish-system，后续 radish-business 等）
 * 均暴露同一形态的 {@code POST /internal/ws/upstream}：连接服务按
 * {@code WebSocketOrderEnum} 的归属模块解析出目标服务名后，经
 * {@code HttpServiceClientFactory} 生成声明式代理转发；业务服务侧由
 * {@code WsUpstreamDispatcher} 按 order 分发给 {@link com.soft.websocket.api.WsUpstreamHandler}。</p>
 *
 * @author cyx
 */
public interface WsUpstreamApi {

    @PostExchange(value = "/upstream", contentType = "application/json;charset=UTF-8")
    void forward(@RequestParam("userId") Long userId,
                 @RequestParam("deviceType") String deviceType,
                 @RequestBody String payload);
}
