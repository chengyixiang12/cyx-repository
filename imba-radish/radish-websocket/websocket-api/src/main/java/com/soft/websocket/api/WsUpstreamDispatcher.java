package com.soft.websocket.api;

import com.soft.websocket.enums.WebSocketOrderEnum;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 业务侧上行指令分发器。
 *
 * <p>各承接 WebSocket 业务指令的服务在启动时构造本类，传入 Spring 容器收集的全部
 * {@link WsUpstreamHandler} Bean；构造阶段校验每条 handler 的 order 必须在
 * {@link WebSocketOrderEnum} 中定义且属于业务指令，重复注册直接启动失败。</p>
 *
 * <p>业务服务的 {@code /internal/ws/upstream} 控制器只需解析 payload 中的 order 并委托
 * {@link #dispatch(String, Long, String, String, WebSocketMessageSender)}，无需重复分发逻辑。</p>
 *
 * @author cyx
 */
@Slf4j
public final class WsUpstreamDispatcher {

    private final Map<String, WsUpstreamHandler<?>> handlers;

    public WsUpstreamDispatcher(List<WsUpstreamHandler<?>> handlerList) {
        Map<String, WsUpstreamHandler<?>> map = new HashMap<>();
        if (handlerList != null) {
            for (WsUpstreamHandler<?> handler : handlerList) {
                String order = handler.getOrder();
                WebSocketOrderEnum orderEnum = WebSocketOrderEnum.fromCode(order)
                        .orElseThrow(() -> new IllegalStateException(
                                "WsUpstreamHandler 注册了未在 WebSocketOrderEnum 定义的指令: " + order));
                if (!orderEnum.isBusiness()) {
                    throw new IllegalStateException(
                            "WsUpstreamHandler 只能注册业务指令, 当前为: " + order);
                }
                WsUpstreamHandler<?> previous = map.putIfAbsent(order, handler);
                if (previous != null) {
                    throw new IllegalStateException(
                            "指令 " + order + " 存在多个 WsUpstreamHandler: "
                                    + previous.getClass().getName() + " / " + handler.getClass().getName());
                }
                log.debug("{}处理器注入成功", order);
            }
        }
        this.handlers = Map.copyOf(map);
    }

    /**
     * 分发一条上行指令；未注册 handler 的指令记日志后忽略
     */
    @SuppressWarnings("unchecked")
    public void dispatch(String order, Long userId, String deviceType, String payload,
                         WebSocketMessageSender messageSender) {
        WsUpstreamHandler<Object> handler = (WsUpstreamHandler<Object>) handlers.get(order);
        if (handler == null) {
            log.warn("业务指令 {} 未注册处理器, userId={}, deviceType={}", order, userId, deviceType);
            return;
        }
        WsUpstreamContext context = new WsUpstreamContext(userId, deviceType, null, messageSender);
        try {
            handler.handle(context, payload);
        } catch (Exception e) {
            log.error("处理业务指令 {} 失败, userId={}", order, userId, e);
        }
    }
}
