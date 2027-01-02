package com.soft.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.utils.TokenIdentityUtil;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.properties.RadishTokenProperty;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.receive.RefreshTokenRequest;
import com.soft.websocket.send.RefreshTokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * token 无感刷新处理器（上行指令 {@code REFRESH_TOKEN}）。
 *
 * <p>已下沉为 websocket 模块的内核指令处理器：校验客户端指纹 → 生成新 token 并原子写入
 * 身份 JSON 与设备表 → 删除旧 token → 直接更新当前连接的 {@code Authorization} attribute，
 * 无需再跨服务调用 {@code /internal/ws/updateToken}。</p>
 *
 * @author cyx
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RefreshTokenHandler implements WebSocketConcreteHandler<String> {

    private final RadishTokenProperty radishTokenProperty;
    private final RedisTemplate<String, Object> redisTemplate;
    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        Long userId = context.userId();
        String deviceType = context.deviceType();
        if (userId == null || deviceType == null) {
            log.warn("REFRESH_TOKEN 缺少用户身份，忽略处理");
            return;
        }

        RefreshTokenRequest request = JSON.parseObject(message.getPayload(), RefreshTokenRequest.class);
        String fingerprint = request == null ? null : request.getFingerprint();

        RefreshTokenResponse response = new RefreshTokenResponse();
        response.setOrder(WebSocketOrderEnum.REFRESH_TOKEN.getCode());

        String fingerprintKey = RedisKeyPrefix.FINGERPRINT.getPrefix() + userId + ":" + deviceType;
        String fingerprintCache = (String) redisTemplate.opsForValue().get(fingerprintKey);
        if (StringUtils.isBlank(fingerprintCache) || !fingerprintCache.equals(fingerprint)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail, userId={}, deviceType={}", userId, deviceType);
            context.send(JSON.toJSONString(response));
            return;
        }

        String userDevicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + userId;
        Object oldTokenObj = redisTemplate.opsForHash().get(userDevicesKey, deviceType);
        String oldToken = oldTokenObj == null ? null : String.valueOf(oldTokenObj);

        TokenIdentityUtil.TokenIdentity oldIdentity = TokenIdentityUtil.read(stringRedisTemplate, oldToken);
        String username = oldIdentity == null ? null : oldIdentity.username();
        if (StringUtils.isBlank(username)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail: current token expired, userId={}, deviceType={}", userId, deviceType);
            context.send(JSON.toJSONString(response));
            return;
        }

        // 主体缓存与 token 同生命周期：缺失说明已被主动失效（用户/角色变更）或已过期，拒绝续期
        String principalKey = RedisKeyPrefix.USER_PRINCIPAL.concat(username);
        if (!Boolean.TRUE.equals(stringRedisTemplate.hasKey(principalKey))) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail: principal cache missing, username={}, userId={}", username, userId);
            context.send(JSON.toJSONString(response));
            return;
        }

        String token = UUID.randomUUID().toString();
        long expire = radishTokenProperty.getExpireTime() == null || radishTokenProperty.getExpireTime() <= 0
                ? 600L : radishTokenProperty.getExpireTime();
        TokenIdentityUtil.save(stringRedisTemplate, token, username, String.valueOf(userId), expire);
        // token 续期时同步续期主体缓存与客户端指纹，保持与 token 同一有效期（radish.token.expire-time）
        if (!Boolean.TRUE.equals(stringRedisTemplate.expire(principalKey, expire, TimeUnit.SECONDS))) {
            log.warn("续期用户主体缓存失败（可能刚被失效）: username={}, userId={}", username, userId);
        }
        if (!Boolean.TRUE.equals(redisTemplate.expire(fingerprintKey, expire, TimeUnit.SECONDS))) {
            log.warn("续期客户端指纹失败（可能刚被失效）: userId={}, deviceType={}", userId, deviceType);
        }
        redisTemplate.opsForHash().put(userDevicesKey, deviceType, token);
        redisTemplate.expire(userDevicesKey, expire, TimeUnit.SECONDS);
        if (StringUtils.isNotBlank(oldToken)) {
            stringRedisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(oldToken));
        }

        // 本进程直接持有会话，同步更新 attribute，供后续心跳检查 token 剩余 TTL 使用
        context.attributes().put(WebSocketConstant.AUTHORIZATION, token);

        log.info("{} token refreshed, deviceType={}", username, deviceType);
        response.setToken(token);
        context.send(JSON.toJSONString(response));
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.REFRESH_TOKEN.getCode();
    }
}
