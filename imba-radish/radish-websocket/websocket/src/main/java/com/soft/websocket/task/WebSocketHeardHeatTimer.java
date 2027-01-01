package com.soft.websocket.task;

import com.soft.websocket.task.SendPingAsync;
import com.soft.websocket.api.WebSocketPresenceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 心跳
 * @author cyx
 * @date 2026-06-18
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class WebSocketHeardHeatTimer {

    private final SendPingAsync sendPingAsync;

    private final WebSocketPresenceService webSocketPresenceService;

    @Scheduled(cron = "*/15 * * * * *")
    public void heartBeat() {
        Set<String> keys = webSocketPresenceService.sessionKeys();
        if (keys.isEmpty()) return;
        keys.forEach(sendPingAsync::send);
    }
}
