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
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * token 无感刷新处理器（上行指令 {@code REFRESH_TOKEN}）。
 *
 * <p>已下沉为 websocket 模块的内核指令处理器：校验客户端指纹 → 生成新 token 并原子写入
 * 身份 Hash 与设备表 → 删除旧 token → 直接更新当前连接的 {@code Authorization} attribute，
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

        String fingerprintCache = (String) redisTemplate.opsForValue()
                .get(RedisKeyPrefix.FINGERPRINT.getPrefix() + userId + ":" + deviceType);
        if (StringUtils.isBlank(fingerprintCache) || !fingerprintCache.equals(fingerprint)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail, userId={}, deviceType={}", userId, deviceType);
            context.send(JSON.toJSONString(response));
            return;
        }

        String userDevicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + userId;
        Object oldTokenObj = redisTemplate.opsForHash().get(userDevicesKey, deviceType);
        String oldToken = oldTokenObj == null ? null : String.valueOf(oldTokenObj);

        TokenIdentityUtil.TokenIdentity oldIdentity = TokenIdentityUtil.read(redisTemplate, oldToken);
        String username = oldIdentity == null ? null : oldIdentity.username();
        if (StringUtils.isBlank(username)) {
            response.setMsg("token刷新失败");
            log.warn("token refresh fail: current token expired, userId={}, deviceType={}", userId, deviceType);
            context.send(JSON.toJSONString(response));
            return;
        }

        String token = UUID.randomUUID().toString();
        long expire = radishTokenProperty.getExpireTime() == null || radishTokenProperty.getExpireTime() <= 0
                ? 600L : radishTokenProperty.getExpireTime();
        TokenIdentityUtil.save(redisTemplate, token, username, String.valueOf(userId), expire);
        redisTemplate.opsForHash().put(userDevicesKey, deviceType, token);
        redisTemplate.expire(userDevicesKey, expire, TimeUnit.SECONDS);
        if (StringUtils.isNotBlank(oldToken)) {
            redisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(oldToken));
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
