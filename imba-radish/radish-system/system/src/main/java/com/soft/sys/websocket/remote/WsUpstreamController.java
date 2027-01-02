package com.soft.sys.websocket.remote;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WsUpstreamDispatcher;
import com.soft.websocket.api.WsUpstreamHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 接收 WS 连接服务转发的上行业务指令，按 order 经 {@link WsUpstreamDispatcher}
 * 分发给业务侧 {@link WsUpstreamHandler}。
 *
 * <p>仅服务间经 {@code WsUpstreamApi} 声明式契约调用；userId / deviceType 已由 WS 服务
 * 握手鉴权确认，网关不对外暴露 {@code /internal/**}。新增业务服务承接指令时复用
 * {@link WsUpstreamDispatcher}，无需复制分发逻辑。</p>
 *
 * @author cyx
 */
@RestController
@RequestMapping("/internal/ws")
public class WsUpstreamController {

    private final WsUpstreamDispatcher upstreamDispatcher;

    private final WebSocketMessageSender webSocketMessageSender;

    public WsUpstreamController(List<WsUpstreamHandler<?>> upstreamHandlers,
                                WebSocketMessageSender webSocketMessageSender) {
        this.upstreamDispatcher = new WsUpstreamDispatcher(upstreamHandlers);
        this.webSocketMessageSender = webSocketMessageSender;
    }

    @PostMapping("/upstream")
    public void upstream(@RequestParam Long userId,
                         @RequestParam String deviceType,
                         @RequestBody String payload) {
        String order = JSON.parseObject(payload).getString("order");
        upstreamDispatcher.dispatch(order, userId, deviceType, payload, webSocketMessageSender);
    }
}
