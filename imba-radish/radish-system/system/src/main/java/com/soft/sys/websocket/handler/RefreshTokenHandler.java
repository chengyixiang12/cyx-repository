package com.soft.sys.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.sys.enums.WebSocketOrderEnum;
import com.soft.sys.properties.RadishProperty;
import com.soft.sys.websocket.remote.RemoteWsClient;
import com.soft.websocket.api.WsUpstreamContext;
import com.soft.websocket.api.WsUpstreamHandler;
import com.soft.websocket.receive.RefreshTokenRequest;
import com.soft.websocket.send.RefreshTokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * token 无感刷新处理器（上行指令 {@code REFRESH_TOKEN}）。
 *
 * <p>认证域仍归 system；刷新后同步通知 WS 连接服务更新 session attributes，
 * 保证后续心跳检查使用新 token。</p>
 *
 * @author cyx
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RefreshTokenHandler implements WsUpstreamHandler<String> {

    private final RadishProperty radishProperty;
    private final RedisTemplate<String, Object> redisTemplate;
    private final RemoteWsClient remoteWsClient;

    @Override
    public void handle(WsUpstreamContext context, String message) {
        RefreshTokenRequest request = JSON.parseObject(message, RefreshTokenRequest.class);
        String fingerprint = request.getFingerprint();
        Long userId = context.userId();
        String deviceType = context.deviceType();

        RefreshTokenResponse response = new RefreshTokenResponse();
        response.setOrder(WebSocketOrderEnum.REFRESH_TOKEN.toString());

        String fingerprintCache = (String) redisTemplate.opsForValue()
                .get(RedisKeyPrefix.FINGERPRINT.getPrefix() + userId + ":" + deviceType);
        if (StringUtils.isBlank(fingerprintCache) || !fingerprintCache.equals(fingerprint)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail, userId={}, deviceType={}", userId, deviceType);
            context.send(response.toJsonString());
            return;
        }

        String userDevicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + userId;
        Object oldTokenObj = redisTemplate.opsForHash().get(userDevicesKey, deviceType);
        String oldToken = oldTokenObj == null ? null : String.valueOf(oldTokenObj);

        String username = (String) redisTemplate.opsForValue()
                .get(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + oldToken);
        if (StringUtils.isBlank(username)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail: current token expired, userId={}, deviceType={}", userId, deviceType);
            context.send(response.toJsonString());
            return;
        }

        String token = UUID.randomUUID().toString();
        long expire = radishProperty.getToken().getExpireTime();
        redisTemplate.opsForValue().set(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token,
                username, expire, TimeUnit.SECONDS);
        // 网关 / WS 鉴权用的 token → userId 键须与新 token 同步写入
        redisTemplate.opsForValue().set(RedisKeyPrefix.TOKEN_USER_ID.getPrefix() + token,
                String.valueOf(userId), expire, TimeUnit.SECONDS);
        redisTemplate.opsForHash().put(userDevicesKey, deviceType, token);
        redisTemplate.expire(userDevicesKey, expire, TimeUnit.SECONDS);
        if (StringUtils.isNotBlank(oldToken)) {
            redisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + oldToken);
            redisTemplate.delete(RedisKeyPrefix.TOKEN_USER_ID.getPrefix() + oldToken);
        }

        remoteWsClient.post(WebSocketConstant.INTERNAL_PATH_UPDATE_TOKEN,
                uri -> uri.queryParam("userId", userId)
                        .queryParam("deviceType", deviceType)
                        .queryParam("token", token));

        log.info("{} token refreshed, deviceType={}", username, deviceType);
        response.setToken(token);
        context.send(response.toJsonString());
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.REFRESH_TOKEN.toString();
    }
}
