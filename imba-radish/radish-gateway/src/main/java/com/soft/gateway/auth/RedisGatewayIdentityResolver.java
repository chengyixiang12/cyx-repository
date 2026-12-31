package com.soft.gateway.auth;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.gateway.constant.GatewayConstant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 基于共享 Redis 的网关身份解析（响应式适配）。
 *
 * <p>解析链路与单体 {@code AuthorizationVerifyFilter} 等价，但刻意不调用
 * {@code UserDetailsService.loadUserByUsername}：
 * <ol>
 *   <li>{@code radish:token:<token>} → username；</li>
 *   <li>{@code radish:token:user:<token>} → userId（登录时与 token 同 TTL 写入，登出时清除）；</li>
 *   <li>仅当上一步缺失时（兼容升级前已登录的旧 token）回退到 {@code radish:users::<username>}
 *       读取 Spring Cache 写入的原始 JSON，取 {@code id} 字段。</li>
 * </ol>
 * 用户明细缓存由 system 的 {@code UsersDetailServiceImpl#loadUserByUsername}（{@code @Cacheable}）写入，
 * 且会被编辑/锁定用户的 {@code @CacheEvict} 清除，因此**不能**作为网关鉴权的唯一数据来源，
 * 否则管理员编辑自己信息后网关立刻 401。此处只读原始 JSON 字符串，不反序列化业务 {@code UserDTO}，
 * 网关 classpath 无需任何业务类。</p>
 *
 * <p>当前用同步 {@link RedisTemplate} 读取（保持与单体一致的 Jackson3 default-typing 序列化语义），
 * 通过 {@link Schedulers#boundedElastic()} 隔离，避免阻塞 Netty event loop。
 * 后续可无感替换为 {@code ReactiveStringRedisTemplate} 或远程校验实现。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisGatewayIdentityResolver implements GatewayIdentityResolver {

    private final RedisTemplate<String, Object> redisTemplate;

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public Mono<GatewayIdentity> resolve(String token) {
        return Mono.<GatewayIdentity>fromCallable(() -> doResolve(token))
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(e -> {
                    log.error("网关身份解析失败: {}", e.getMessage());
                    return Mono.empty();
                });
    }

    private GatewayIdentity doResolve(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        Object usernameValue = redisTemplate.opsForValue()
                .get(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token));
        if (!(usernameValue instanceof String username) || username.isBlank()) {
            log.info("token 无效或已过期");
            return null;
        }
        Long userId = resolveUserId(token, username);
        if (userId == null) {
            log.warn("用户 {} 的 token 身份信息缺失，拒绝放行", username);
            return null;
        }
        return new GatewayIdentity(userId, username, token);
    }

    /**
     * 优先读与 token 同生命周期的独立身份键；缺失时（升级前已登录的旧 token）
     * 回退到用户明细缓存，保证平滑过渡。
     */
    private Long resolveUserId(String token, String username) {
        Object cached = redisTemplate.opsForValue().get(RedisKeyPrefix.TOKEN_USER_ID.concat(token));
        if (cached instanceof String userIdText && !userIdText.isBlank()) {
            try {
                return Long.valueOf(userIdText);
            } catch (NumberFormatException e) {
                log.warn("token 用户 ID 非法: {}", userIdText);
            }
        }
        return resolveUserIdFromUserCache(username);
    }

    /**
     * 从用户缓存原始 JSON 中取 id。兼容 default typing 的两种输出形式：
     * {@code {"@class":...,"id":...}} 与 {@code ["com.soft...UserDTO", {...}]}。
     */
    private Long resolveUserIdFromUserCache(String username) {
        String raw = stringRedisTemplate.opsForValue().get(RedisKeyPrefix.USER_INFO.concat(username));
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            JSONObject json = extractObject(JSON.parse(raw));
            return json == null ? null : json.getLong(GatewayConstant.USER_INFO_ID_FIELD);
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
