package com.soft.ws.auth;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.ws.constant.WsConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于共享 Redis 的 WS 服务身份解析。
 *
 * <p>解析链路与单体的 {@code WebSocketInterceptor} 等价，但不依赖
 * {@code UserDetailsService} / 业务 {@code UserDTO}：
 * <ol>
 *   <li>{@code radish:token:<token>} → username；</li>
 *   <li>{@code radish:users::<username>} → 读取 Spring Cache 写入的原始 JSON，取 {@code id} 得到 userId。</li>
 * </ol>
 * 用户缓存由 system 服务的 {@code UsersDetailServiceImpl#loadUserByUsername}（{@code @Cacheable}）写入；
 * 此处只读原始 JSON 字符串，因此本服务 classpath 无需任何业务类。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisWsIdentityResolver implements WsIdentityResolver {

    private final RedisTemplate<String, Object> redisTemplate;

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public WsIdentity resolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Object usernameValue = redisTemplate.opsForValue()
                .get(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token));
        if (!(usernameValue instanceof String username) || username.isBlank()) {
            log.info("token 无效或已过期");
            return null;
        }
        Long userId = resolveUserId(username);
        if (userId == null) {
            log.warn("用户 {} 的身份缓存缺失或不含 id，拒绝握手", username);
            return null;
        }
        return new WsIdentity(userId, username, token);
    }

    /**
     * 从用户缓存原始 JSON 中取 id。兼容 default typing 的两种输出形式：
     * {@code {"@class":...,"id":...}} 与 {@code ["com.soft...UserDTO", {...}]}。
     */
    private Long resolveUserId(String username) {
        String raw = stringRedisTemplate.opsForValue().get(RedisKeyPrefix.USER_INFO.concat(username));
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            JSONObject json = extractObject(JSON.parse(raw));
            return json == null ? null : json.getLong(WsConstant.USER_INFO_ID_FIELD);
        } catch (Exception e) {
            log.warn("解析用户身份缓存失败: {}", e.getMessage());
            return null;
        }
    }

    private JSONObject extractObject(Object parsed) {
        if (parsed instanceof JSONObject object) {
            return object;
        }
        if (parsed instanceof JSONArray array) {
            for (Object item : array) {
                if (item instanceof JSONObject object) {
                    return object;
                }
            }
        }
        return null;
    }
}
