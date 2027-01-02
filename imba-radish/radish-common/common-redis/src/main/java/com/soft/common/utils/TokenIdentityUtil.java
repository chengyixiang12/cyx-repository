package com.soft.common.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.soft.common.constants.TokenConstant;
import com.soft.common.enums.RedisKeyPrefix;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.concurrent.TimeUnit;

/**
 * token 身份键的统一读写入口，供 system / 网关 / WS 服务共用，保证三处结构认知一致。
 *
 * <p>结构：{@code radish:token:<token>} 存 JSON 字符串
 * {@code {"username":"...","userId":"..."}}（userId 用字符串避免 Long 精度丢失），
 * 用 {@code SET ... EX} 一条命令原子写入并与 token 同 TTL，登出/强制下线只需删除这一个 key。</p>
 *
 * <p>刻意与 {@code radish:user-principal:<username>} 共享主体缓存隔离：后者会因用户/角色变更失效
 * 且带兜底 TTL，而网关鉴权发生在请求到达业务服务之前，无法回源重建缓存。</p>
 *
 * @author cyx
 */
public final class TokenIdentityUtil {

    private TokenIdentityUtil() {
    }

    /**
     * token 身份信息；userId 为字符串形式的用户 ID
     */
    public record TokenIdentity(String username, String userId) {
    }

    /**
     * 原子写入身份 JSON 并设置与 token 一致的 TTL
     */
    public static void save(StringRedisTemplate stringRedisTemplate, String token,
                            String username, String userId, long expireSeconds) {
        JSONObject json = new JSONObject();
        json.put(TokenConstant.TOKEN_FIELD_USERNAME, username);
        json.put(TokenConstant.TOKEN_FIELD_USER_ID, userId);
        stringRedisTemplate.opsForValue().set(
                RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token),
                json.toJSONString(), expireSeconds, TimeUnit.SECONDS);
    }

    /**
     * 读取身份信息；key 不存在返回 null
     */
    public static TokenIdentity read(StringRedisTemplate stringRedisTemplate, String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        String raw = stringRedisTemplate.opsForValue().get(RedisKeyPrefix.AUTHORIZATION_USERNAME.concat(token));
        if (raw == null || raw.isBlank()) {
            return null;
        }
        JSONObject json = JSON.parseObject(raw);
        return new TokenIdentity(json.getString(TokenConstant.TOKEN_FIELD_USERNAME),
                json.getString(TokenConstant.TOKEN_FIELD_USER_ID));
    }
}
