package com.soft.sys.websocket.remote;

import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.websocket.api.WebSocketPresenceService;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.core.ParameterizedTypeReference;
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

    private final RemoteWsClient remoteWsClient;

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public boolean isOnline(Long userId, String deviceType) {
        return Boolean.TRUE.equals(remoteWsClient.get(WebSocketConstant.INTERNAL_PATH_ONLINE,
                uri -> uri.queryParam("userId", userId).queryParam("deviceType", deviceType),
                new ParameterizedTypeReference<Boolean>() {}));
    }

    @Override
    public boolean isOnlineAnyDevice(Long userId) {
        return Boolean.TRUE.equals(remoteWsClient.get(WebSocketConstant.INTERNAL_PATH_ONLINE_ANY,
                uri -> uri.queryParam("userId", userId),
                new ParameterizedTypeReference<Boolean>() {}));
    }

    @Override
    public void closeDevice(Long userId, String deviceType) {
        remoteWsClient.post(WebSocketConstant.INTERNAL_PATH_CLOSE_DEVICE,
                uri -> uri.queryParam("userId", userId).queryParam("deviceType", deviceType));
    }

    @Override
    public void closeSessions(Long userId) {
        remoteWsClient.post(WebSocketConstant.INTERNAL_PATH_CLOSE_SESSIONS,
                uri -> uri.queryParam("userId", userId));
    }

    @Override
    public void closeAll() {
        remoteWsClient.post(WebSocketConstant.INTERNAL_PATH_CLOSE_ALL, uri -> uri);
    }

    @Override
    public Set<String> sessionKeys() {
        Set<String> keys = remoteWsClient.get(WebSocketConstant.INTERNAL_PATH_SESSION_KEYS,
                uri -> uri, new ParameterizedTypeReference<Set<String>>() {});
        return keys == null ? Set.of() : keys;
    }

    @Override
    public void kick(Long userId, String deviceType, String msg) throws IOException {
        // 先通知 WS 服务下发 FORCE_OFFLINE 并关闭会话，再清理认证域数据
        remoteWsClient.post(WebSocketConstant.INTERNAL_PATH_KICK, uri -> uri
                .queryParam("userId", userId)
                .queryParam("deviceType", StringUtils.defaultString(deviceType))
                .queryParam("msg", StringUtils.defaultString(msg)));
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
            redisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token);
            // 网关 / WS 鉴权用的 token → userId 键须与 token 一并清除
            redisTemplate.delete(RedisKeyPrefix.TOKEN_USER_ID.getPrefix() + token);
        }
        if (StringUtils.isNotBlank(deviceType)) {
            redisTemplate.delete(RedisKeyPrefix.FINGERPRINT.getPrefix() + userId + ":" + deviceType);
        }
    }
}
