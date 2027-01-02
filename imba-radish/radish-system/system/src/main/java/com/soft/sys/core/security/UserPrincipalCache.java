package com.soft.sys.core.security;

import com.alibaba.fastjson2.JSON;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.security.api.PrincipalData;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 用户安全主体缓存维护：按 username 单键写入中性 JSON（不含 {@code @class} 与 password）。
 *
 * <p>key 为 {@code radish:user-principal:<username>}，主键即登录名（sys_user.username 唯一索引保证），
 * 请求鉴权直接按网关注入的 username 读取；不再需要 userId 主键 + username→userId 反向索引两套 key，
 * 用户变更（编辑/锁定/删除/改名/角色变更）直接按 username 失效即可。</p>
 *
 * <p>有效期与 token 保持一致：登录时传入 {@code radish.token.expire-time}（秒），
 * token 无感刷新时由 {@code RefreshTokenHandler} 同步续期本 key（两侧使用同一 TTL 配置键）。
 * 缓存值由 {@link PrincipalData#toCacheCopy()} 生成，密码散列永远不会进入 Redis。</p>
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class UserPrincipalCache {

    private final StringRedisTemplate stringRedisTemplate;

    /**
     * 写入主体缓存（自动剔除密码）
     *
     * @param ttlSeconds 过期时间（秒），应与 token 过期时间一致
     */
    public void put(PrincipalData data, long ttlSeconds) {
        if (data == null || !StringUtils.hasText(data.getUsername()) || ttlSeconds <= 0) {
            return;
        }
        stringRedisTemplate.opsForValue().set(key(data.getUsername()),
                JSON.toJSONString(data.toCacheCopy()),
                ttlSeconds, TimeUnit.SECONDS);
    }

    /**
     * 按 username 读取主体数据，不存在返回 null
     */
    public PrincipalData get(String username) {
        if (!StringUtils.hasText(username)) {
            return null;
        }
        String json = stringRedisTemplate.opsForValue().get(key(username));
        return StringUtils.hasText(json) ? JSON.parseObject(json, PrincipalData.class) : null;
    }

    /**
     * 按 username 失效主体缓存
     */
    public void evict(String username) {
        if (!StringUtils.hasText(username)) {
            return;
        }
        stringRedisTemplate.delete(key(username));
    }

    /**
     * 批量失效（如角色删除导致用户角色绑定变化时）
     */
    public void evictAll() {
        Set<String> keys = stringRedisTemplate.keys(RedisKeyPrefix.USER_PRINCIPAL.getPrefix() + "*");
        if (keys != null && !keys.isEmpty()) {
            stringRedisTemplate.delete(keys);
        }
    }

    private String key(String username) {
        return RedisKeyPrefix.USER_PRINCIPAL.concat(username);
    }
}
