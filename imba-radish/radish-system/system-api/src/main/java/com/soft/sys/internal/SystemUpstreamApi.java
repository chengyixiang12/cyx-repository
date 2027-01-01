package com.soft.sys.internal;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.PostExchange;

/**
 * {@code radish-system} 的 {@code /internal/ws/upstream} 上行指令端点契约。
 *
 * <p>契约归服务提供方（{@code system-api}），由 WS 连接服务经服务发现转发业务指令时使用，
 * 与 {@code com.soft.websocket.internal.WsInternalApi} 方向相反。</p>
 *
 * @author cyx
 */
public interface SystemUpstreamApi {

    @PostExchange(value = "/upstream", contentType = "application/json;charset=UTF-8")
    void forward(@RequestParam("userId") Long userId,
                 @RequestParam("deviceType") String deviceType,
                 @RequestBody String payload);
}
