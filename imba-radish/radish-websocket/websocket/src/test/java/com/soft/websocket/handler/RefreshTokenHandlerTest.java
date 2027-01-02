package com.soft.websocket.handler;

import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.websocket.api.WsContext;
import com.soft.websocket.properties.RadishTokenProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link RefreshTokenHandler} token 无感刷新测试：校验 token / 主体缓存 / 客户端指纹 / 设备表同 TTL 续期。
 *
 * @author cyx
 */
@ExtendWith(MockitoExtension.class)
class RefreshTokenHandlerTest {

    @Mock
    private RadishTokenProperty radishTokenProperty;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private StringRedisTemplate stringRedisTemplate;

    @Mock
    private ValueOperations<String, Object> redisValueOps;

    @Mock
    private ValueOperations<String, String> stringValueOps;

    @Mock
    private HashOperations<String, Object, Object> redisHashOps;

    private RefreshTokenHandler handler;

    private WebSocketSession session;

    private Map<String, Object> attributes;

    private WsContext context;

    private final String fingerprintKey = RedisKeyPrefix.FINGERPRINT.getPrefix() + 42L + ":web";

    private final String userDevicesKey = RedisKeyPrefix.USER_DEVICES.getPrefix() + 42L;

    private final String principalKey = RedisKeyPrefix.USER_PRINCIPAL.concat("alice");

    @BeforeEach
    void setUp() {
        handler = new RefreshTokenHandler(radishTokenProperty, redisTemplate, stringRedisTemplate);
        session = mock(WebSocketSession.class);
        attributes = new HashMap<>();
        attributes.put(WebSocketConstant.WS_USER_ID, 42L);
        attributes.put(WebSocketConstant.DEVICE_TYPE, "web");
        lenient().when(session.getAttributes()).thenReturn(attributes);
        context = WsContext.of(session);

        lenient().when(radishTokenProperty.getExpireTime()).thenReturn(600);
        lenient().when(redisTemplate.opsForValue()).thenReturn(redisValueOps);
        lenient().when(redisTemplate.opsForHash()).thenReturn(redisHashOps);
        lenient().when(stringRedisTemplate.opsForValue()).thenReturn(stringValueOps);
        lenient().when(redisValueOps.get(fingerprintKey)).thenReturn("fp-1");
        lenient().when(redisHashOps.get(userDevicesKey, "web")).thenReturn("old-token");
        lenient().when(stringValueOps.get(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat("old-token")))
                .thenReturn("{\"username\":\"alice\",\"userId\":\"42\"}");
    }

    private TextMessage request() {
        return new TextMessage("{\"order\":\"REFRESH_TOKEN\",\"fingerprint\":\"fp-1\"}");
    }

    @Test
    void refreshRenewsPrincipalAndFingerprintToSameTtl() throws Exception {
        when(stringRedisTemplate.hasKey(principalKey)).thenReturn(true);
        when(stringRedisTemplate.expire(eq(principalKey), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(redisTemplate.expire(eq(fingerprintKey), anyLong(), any(TimeUnit.class))).thenReturn(true);

        handler.handle(context, request());

        // 新 token 写入：TTL 与 radish.token.expire-time 一致
        ArgumentCaptor<String> keyCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        verify(stringValueOps).set(keyCaptor.capture(), jsonCaptor.capture(), eq(600L), eq(TimeUnit.SECONDS));
        String newToken = keyCaptor.getValue().substring(RedisKeyPrefix.AUTHORIZATION_USERNAME.getPrefix().length());
        assertTrue(jsonCaptor.getValue().contains("\"username\":\"alice\""));
        assertTrue(jsonCaptor.getValue().contains("\"userId\":\"42\""));

        // 主体缓存、客户端指纹、设备表均续期到同一 TTL
        verify(stringRedisTemplate).expire(principalKey, 600L, TimeUnit.SECONDS);
        verify(redisTemplate).expire(fingerprintKey, 600L, TimeUnit.SECONDS);
        verify(redisTemplate).expire(userDevicesKey, 600L, TimeUnit.SECONDS);
        // 设备表更新、旧 token 删除、会话 attribute 更新
        verify(redisHashOps).put(userDevicesKey, "web", newToken);
        verify(stringRedisTemplate).delete(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat("old-token"));
        assertEquals(newToken, attributes.get(WebSocketConstant.AUTHORIZATION));

        ArgumentCaptor<TextMessage> messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session, times(1)).sendMessage(messageCaptor.capture());
        assertNotNull(messageCaptor.getValue().getPayload());
        assertTrue(messageCaptor.getValue().getPayload().contains(newToken));
    }

    @Test
    void refreshRejectedWhenPrincipalCacheMissing() throws Exception {
        when(stringRedisTemplate.hasKey(principalKey)).thenReturn(false);

        handler.handle(context, request());

        // 不生成新 token、不续期任何 key
        verify(stringValueOps, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        verify(stringRedisTemplate, never()).expire(anyString(), anyLong(), any(TimeUnit.class));
        verify(redisTemplate, never()).expire(anyString(), anyLong(), any(TimeUnit.class));
        verify(redisHashOps, never()).put(anyString(), anyString(), anyString());

        ArgumentCaptor<TextMessage> messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(messageCaptor.capture());
        assertTrue(messageCaptor.getValue().getPayload().contains("token刷新失败"));
    }

    @Test
    void refreshRejectedWhenFingerprintMismatch() throws Exception {
        when(redisValueOps.get(fingerprintKey)).thenReturn("other-fp");

        handler.handle(context, request());

        verify(stringValueOps, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        verify(redisTemplate, never()).expire(anyString(), anyLong(), any(TimeUnit.class));
        ArgumentCaptor<TextMessage> messageCaptor = ArgumentCaptor.forClass(TextMessage.class);
        verify(session).sendMessage(messageCaptor.capture());
        assertTrue(messageCaptor.getValue().getPayload().contains("token刷新失败"));
    }
}
