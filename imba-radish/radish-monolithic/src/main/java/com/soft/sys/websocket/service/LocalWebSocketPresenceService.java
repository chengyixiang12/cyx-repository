package com.soft.sys.websocket.service;

import com.soft.websocket.api.WebSocketPresenceService;
import com.soft.websocket.session.WebSocketSessionManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Set;

/**
 * 单体阶段的在线状态门面实现：委托内存会话管理器与强制下线服务。
 *
 * @author cyx
 */
@Service
@RequiredArgsConstructor
public class LocalWebSocketPresenceService implements WebSocketPresenceService {

    private final ForceOfflineService forceOfflineService;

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
        forceOfflineService.kick(userId, deviceType, msg);
    }
}
