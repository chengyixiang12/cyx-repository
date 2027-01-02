package com.soft.websocket;

import com.alibaba.fastjson2.JSON;
import com.soft.websocket.api.WebSocketMessageSender;
import com.soft.websocket.api.WebSocketPresenceService;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.send.ForceOfflineResponse;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Set;

/**
 * WS 服务在线状态门面实现。
 *
 * <p>本服务是唯一持有 {@link WebSocketSessionManager} 内存会话表的进程，因此心跳调度
 * （radish-websocket 的 WebSocketHeardHeatTimer）与在线查询都由本实现提供。</p>
 *
 * <p>与单体 {@code LocalWebSocketPresenceService} 的差别：{@code kick} 只负责下发
 * FORCE_OFFLINE 指令并关闭本地会话；token / USER_DEVICES / FINGERPRINT 属认证域，
 * 由 system 服务在调用方一侧清理。微服务阶段 system 服务通过远程门面调用本能力。</p>
 *
 * @author cyx
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WsPresenceService implements WebSocketPresenceService {

    private final WebSocketMessageSender webSocketMessageSender;

    @Override
    public boolean isOnline(Long userId, String deviceType) {
        return WebSocketSessionManager.isOnline(userId, deviceType);
    }

    @Override
    public boolean isOnlineAnyDevice(Long userId) {
        return !WebSocketSessionManager.getSessions(userId).isEmpty();
    }

    @Override
    public void closeDevice(Long userId, String deviceType) {
        WebSocketSessionManager.removeSession(userId, deviceType);
    }

    @Override
    public void closeSessions(Long userId) {
        WebSocketSessionManager.removeAll(userId);
    }

    @Override
    public void closeAll() {
        WebSocketSessionManager.clear();
    }

    @Override
    public Set<String> sessionKeys() {
        return WebSocketSessionManager.getKeys();
    }

    @Override
    public void kick(Long userId, String deviceType, String msg) throws IOException {
        ForceOfflineResponse response = new ForceOfflineResponse();
        response.setOrder(WebSocketOrderEnum.FORCE_OFFLINE.getCode());
        response.setMsg(msg);
        String payload = JSON.toJSONString(response);
        if (deviceType == null || deviceType.isBlank()) {
            webSocketMessageSender.sendToUser(userId, payload);
            WebSocketSessionManager.removeAll(userId);
        } else {
            webSocketMessageSender.sendToDevice(userId, deviceType, payload);
            WebSocketSessionManager.removeSession(userId, deviceType);
        }
        log.info("强制下线指令已下发: userId={}, deviceType={}", userId, deviceType);
    }
}
