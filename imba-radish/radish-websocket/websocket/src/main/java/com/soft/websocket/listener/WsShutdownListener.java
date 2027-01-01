package com.soft.websocket.listener;

import com.soft.websocket.api.WebSocketPresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;

/**
 * WS 服务关闭时清理长连接（由 system 的 ApplicationShutdownListener 迁移而来）。
 *
 * @author cyx
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class WsShutdownListener implements ApplicationListener<ContextClosedEvent>, Ordered {

    private final WebSocketPresenceService webSocketPresenceService;

    @Override
    public void onApplicationEvent(ContextClosedEvent event) {
        try {
            log.info("开始清理 WebSocket 连接...");
            webSocketPresenceService.closeAll();
        } catch (Exception e) {
            log.error("关闭 WebSocket 连接时出错", e);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE;
    }
}
