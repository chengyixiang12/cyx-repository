package com.soft.sys.websocket.remote;

import com.soft.websocket.internal.WsInternalApi;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.websocket.api.WebSocketPresenceService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * 在线状态与强制下线远程门面：连接状态归 radish-websocket，
 * 认证域数据（token / USER_DEVICES / FINGERPRINT）归 system，kick 时两处同时清理。
 *
 * @author cyx
 */
@Service
@RequiredArgsConstructor
public class RemoteWebSocketPresenceService implements WebSocketPresenceService {

    private final WsInternalApi wsInternalApi;

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean isOnline(Long userId, String deviceType) {
        return RemoteWsFallback.get("/online",
                () -> wsInternalApi.isOnline(userId, deviceType), false);
    }

    @Override
    public boolean isOnlineAnyDevice(Long userId) {
        return RemoteWsFallback.get("/onlineAny",
                () -> wsInternalApi.isOnlineAnyDevice(userId), false);
    }

    @Override
    public void closeDevice(Long userId, String deviceType) {
        RemoteWsFallback.run("/closeDevice",
                () -> wsInternalApi.closeDevice(userId, deviceType));
    }

    @Override
    public void closeSessions(Long userId) {
        RemoteWsFallback.run("/closeSessions",
                () -> wsInternalApi.closeSessions(userId));
    }

    @Override
    public void closeAll() {
        RemoteWsFallback.run("/closeAll", wsInternalApi::closeAll);
    }

    @Override
    public Set<String> sessionKeys() {
        return RemoteWsFallback.get("/sessionKeys",
                wsInternalApi::sessionKeys, Set.<String>of());
    }

    @Override
    public void kick(Long userId, String deviceType, String msg) throws IOException {
        // 先通知 WS 服务下发 FORCE_OFFLINE 并关闭会话，再清理认证域数据
        RemoteWsFallback.run("/kick",
                () -> wsInternalApi.kick(userId,
                        StringUtils.defaultString(deviceType), StringUtils.defaultString(msg)));
        cleanupAuth(userId, deviceType);
    }

    /**
     * 清理该用户（或指定设备）的 token、设备记录与指纹缓存。
     */
    private void cleanupAuth(Long userId, String deviceType) {
        String devicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + userId;
        if (StringUtils.isBlank(deviceType)) {
            Map<Object, Object> devices = redisTemplate.opsForHash().entries(devicesKey);
            for (Map.Entry<Object, Object> entry : devices.entrySet()) {
                String type = String.valueOf(entry.getKey());
                String token = String.valueOf(entry.getValue());
                deleteTokenAndFingerprint(userId, type, token);
            }
            redisTemplate.delete(devicesKey);
        } else {
            String token = (String) redisTemplate.opsForHash().get(devicesKey, deviceType);
            deleteTokenAndFingerprint(userId, deviceType, token);
            redisTemplate.opsForHash().delete(devicesKey, deviceType);
        }
    }

    private void deleteTokenAndFingerprint(Long userId, String deviceType, String token) {
        if (StringUtils.isNotBlank(token)) {
            redisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token));
        }
        if (StringUtils.isNotBlank(deviceType)) {
            redisTemplate.delete(RedisKeyPrefix.FINGERPRINT.getPrefix() + userId + ":" + deviceType);
        }
    }
}
