package com.soft.common.utils;

import com.soft.common.constants.TokenConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.exception.GlobalException;
import org.springframework.data.redis.core.RedisOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.SessionCallback;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * token 身份键的统一读写入口，供 system / 网关 / WS 服务共用，保证三处结构认知一致。
 *
 * <p>结构：{@code radish:token:<token>} 为 Hash，两个 field
 * {@code username} / {@code userId}（均为字符串，userId 用字符串避免 Long 精度丢失），
 * 与 token 同 TTL。{@code putAll} 与 {@code expire} 放进同一个 MULTI/EXEC 事务，
 * 不会出现只有 username 没有 userId 的半状态，也不会留下永不过期的身份键；
 * 登出/强制下线只需删除这一个 key。</p>
 *
 * <p>兼容升级前已登录的旧 token：彼时该键是 String（值为 username），对其执行 Hash 命令会抛
 * WRONGTYPE。此处仅在确认异常为 WRONGTYPE 时回退成 String 读，userId 返回 null，
 * 由调用方回退到用户明细缓存取 id；其它 Redis 异常照常抛出，不掩盖连接故障。
 * 旧 token 过期或重新登录后自动切到 Hash 结构。</p>
 *
 * @author cyx
 */
public final class TokenIdentityUtil {

    private TokenIdentityUtil() {
    }

    /**
     * token 身份信息；userId 为 null 表示旧结构或字段缺失，需要回退用户明细缓存。
     */
    public record TokenIdentity(String username, String userId) {
    }

    /**
     * 原子写入两个身份字段并设置 TTL。
     *
     * <p>用 {@link SessionCallback} 把 {@code putAll} 与 {@code expire} 包进同一个 MULTI/EXEC 事务：
     * SessionCallback 保证事务内命令复用同一绑定连接，且不需要开启
     * {@code RedisTemplate#setEnableTransactionSupport}（避免影响其它 Redis 操作）。</p>
     */
    public static void save(RedisTemplate<String, Object> redisTemplate, String token,
                            String username, String userId, long expireSeconds) {
        String key = RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token);
        Map<String, Object> fields = new HashMap<>(2);
        fields.put(TokenConstant.TOKEN_HASH_FIELD_USERNAME, username);
        fields.put(TokenConstant.TOKEN_HASH_FIELD_USER_ID, userId);

        List<Object> results = redisTemplate.execute(new SessionCallback<List<Object>>() {
            @Override
            @SuppressWarnings({"rawtypes", "unchecked"})
            public <K, V> List<Object> execute(RedisOperations<K, V> operations) {
                // execute 是泛型方法，用原始类型绕开 K/V 擦除带来的强转
                RedisOperations raw = operations;
                raw.multi();
                raw.opsForHash().putAll(key, fields);
                raw.expire(key, expireSeconds, TimeUnit.SECONDS);
                return operations.exec();
            }
        });

        // MULTI 内命令报错不会中断 EXEC，而是把异常对象混在结果列表里；
        // 不检出的话会静默写入半个身份：登录成功但后续鉴权全 401 且没有任何报错
        if (results == null) {
            throw new GlobalException("token 身份写入事务未提交");
        }
        for (Object result : results) {
            if (result instanceof Throwable cause) {
                throw new GlobalException("token 身份写入事务执行失败", cause);
            }
        }
    }

    /**
     * 读取身份信息；key 不存在返回 null。
     */
    public static TokenIdentity read(RedisTemplate<String, Object> redisTemplate, String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String key = RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token);
        try {
            Map<Object, Object> entries = redisTemplate.opsForHash().entries(key);
            if (entries.isEmpty()) {
                return null;
            }
            return new TokenIdentity(text(entries.get(TokenConstant.TOKEN_HASH_FIELD_USERNAME)),
                    text(entries.get(TokenConstant.TOKEN_HASH_FIELD_USER_ID)));
        } catch (RuntimeException e) {
            // 不绑定 Spring 对 WRONGTYPE 的具体包装类型，按 cause 链特征识别；
            // 非 WRONGTYPE 一律原样抛出，不掩盖连接故障等真实异常
            if (!isWrongType(e)) {
                throw e;
            }
            Object legacy = redisTemplate.opsForValue().get(key);
            return legacy instanceof String username && !username.isBlank()
                    ? new TokenIdentity(username, null) : null;
        }
    }

    private static String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static boolean isWrongType(Throwable e) {
        for (Throwable current = e; current != null; current = current.getCause()) {
            String message = current.getMessage();
            if (message != null && message.contains("WRONGTYPE")) {
                return true;
            }
        }
        return false;
    }
}
