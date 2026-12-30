package com.soft.sys.websocket.handler;

import com.alibaba.fastjson2.JSON;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.constants.WebSocketConstant;
import com.soft.sys.enums.WebSocketOrderEnum;
import com.soft.sys.model.dto.UserDTO;
import com.soft.sys.properties.RadishProperty;
import com.soft.websocket.api.WebSocketConcreteHandler;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.receive.RefreshTokenRequest;
import com.soft.websocket.send.RefreshTokenResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.AbstractWebSocketMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * @author cyq
 * @date 2025/11/21
 * @description
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RefreshTokenHandler implements WebSocketConcreteHandler<String> {

    private final RadishProperty radishProperty;

    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void handle(WsContext context, AbstractWebSocketMessage<String> message) throws IOException {
        WebSocketSession session = context.session();

        RefreshTokenRequest refreshTokenRecParm = JSON.parseObject(message.getPayload(), RefreshTokenRequest.class);
        String fingerprint = refreshTokenRecParm.getFingerprint();

        UserDTO userDto = (UserDTO) session.getAttributes().get(WebSocketConstant.WEBSOCKET_USER);
        String deviceType = (String) session.getAttributes().get(WebSocketConstant.DEVICE_TYPE);
        String oldToken = (String) session.getAttributes().get(WebSocketConstant.AUTHORIZATION);

        RefreshTokenResponse refreshTokenSendParam = new RefreshTokenResponse();
        refreshTokenSendParam.setOrder(WebSocketOrderEnum.REFRESH_TOKEN.toString());

        String fingerprintCache = (String) redisTemplate.opsForValue()
                .get(RedisKeyPrefix.FINGERPRINT.getPrefix() + userDto.getId() + ":" + deviceType);
        if (StringUtils.isBlank(fingerprintCache) || !fingerprintCache.equals(fingerprint)) {
            refreshTokenSendParam.setMsg("token刷新失败");
            log.warn("token refresh fail");
            session.sendMessage(new TextMessage(refreshTokenSendParam.toJsonString()));
            return;
        }

        String token = UUID.randomUUID().toString();
        long expire = radishProperty.getToken().getExpireTime();
        // 更新attributes的token
        session.getAttributes().put(WebSocketConstant.AUTHORIZATION, token);
        // 存储token，并更新该设备对应的 token 记录
        redisTemplate.opsForValue().set(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + token,
                userDto.getUsername(), expire, TimeUnit.SECONDS);
        redisTemplate.opsForHash().put(RedisKeyPrefix.USER_DEVICES.getPrefix() + userDto.getId(), deviceType, token);
        redisTemplate.expire(RedisKeyPrefix.USER_DEVICES.getPrefix() + userDto.getId(), expire, TimeUnit.SECONDS);
        // 旧 token 立即失效
        if (StringUtils.isNotBlank(oldToken)) {
            redisTemplate.delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix() + oldToken);
        }
        log.info("{} token refreshed, deviceType={}", userDto.getUsername(), deviceType);
        refreshTokenSendParam.setToken(token);
        session.sendMessage(new TextMessage(refreshTokenSendParam.toJsonString()));
    }

    @Override
    public String getOrder() {
        return WebSocketOrderEnum.REFRESH_TOKEN.toString();
    }
}
