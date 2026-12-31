package com.soft.sys.websocket.remote;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.WebSocketConstant;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsUpstreamContext;
import com.soft.websocket.api.WsUpstreamHandler;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 接收 WS 连接服务转发的上行业务指令，按 order 分发给业务侧 {@link WsUpstreamHandler}。
 *
 * <p>仅服务间通过 {@code lb://radish-system} 调用；userId / deviceType 已由 WS 服务
 * 握手鉴权确认，网关不对外暴露 {@code /internal/**}。</p>
 *
 * @author cyx
 */
@Slf4j
@RestController
@RequestMapping(WebSocketConstant.INTERNAL_BASE_PATH)
@RequiredArgsConstructor
public class WsUpstreamController {

    private final List<WsUpstreamHandler<?>> upstreamHandlers;

    private final WebSocketMessageSender webSocketMessageSender;

    @PostMapping(WebSocketConstant.INTERNAL_PATH_UPSTREAM)
    @SuppressWarnings("unchecked")
    public void upstream(@RequestParam Long userId,
                         @RequestParam String deviceType,
                         @RequestBody String payload) {
        String order = JSON.parseObject(payload).getString("order");
        WsUpstreamHandler<Object> handler = upstreamHandlers.stream()
                .filter(h -> h.getOrder().equals(order))
                .map(h -> (WsUpstreamHandler<Object>) h)
                .findFirst()
                .orElse(null);
        if (handler == null) {
            log.warn("业务指令 {} 未注册处理器, userId={}, deviceType={}", order, userId, deviceType);
            return;
        }
        WsUpstreamContext context = new WsUpstreamContext(userId, deviceType, null, webSocketMessageSender);
        try {
            handler.handle(context, payload);
        } catch (Exception e) {
            log.error("处理业务指令 {} 失败, userId={}", order, userId, e);
        }
    }
}
