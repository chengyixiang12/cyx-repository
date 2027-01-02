package com.soft.security.redis;

import com.alibaba.fastjson2.JSON;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.security.api.PrincipalData;
import com.soft.security.api.PrincipalResolver;
import com.soft.security.api.SecurityUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.util.StringUtils;

/**
 * 各业务服务共用的 Redis 主体解析器：按网关注入的 username 读取共享主体缓存装配安全上下文。
 *
 * <p>缓存 key 为 {@code radish:user-principal:<username>}，value 为 {@link PrincipalData}
 * 的纯 JSON（不含 {@code @class} 与 password），由 system 登录成功后写入。
 * 读取后仍需同时校验网关注入的不可变 userId 与缓存中的 id 一致，避免用户名被改名/回收后
 * 旧 token 冒用新用户；校验启用/过期/锁定标志，任一不满足直接拒绝（401）。
 * 缓存缺失时不回源用户库、不调用 {@code UserDetailsService}，由登录流程重新预热。</p>
 *
 * <p>不加 {@code @Component}，由各业务模块的配置类按需注册。</p>
 *
 * @author cyx
 */
@Slf4j
@RequiredArgsConstructor
public class RedisPrincipalResolver implements PrincipalResolver {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public SecurityUser resolve(Long userId, String username) {
        if (userId == null || !StringUtils.hasText(username)) {
            return null;
        }
        String json;
        try {
            json = stringRedisTemplate.opsForValue().get(RedisKeyPrefix.USER_PRINCIPAL.concat(username));
        } catch (Exception e) {
            log.error("读取用户主体缓存失败: userId={}, userName={}", userId, username, e);
            return null;
        }
        if (!StringUtils.hasText(json)) {
            log.info("用户主体缓存不存在: userId={}, userName={}", userId, username);
            return null;
        }
        PrincipalData data;
        try {
            data = JSON.parseObject(json, PrincipalData.class);
        } catch (Exception e) {
            log.error("解析用户主体缓存失败: userId={}, userName={}", userId, username, e);
            return null;
        }
        if (data == null || !userId.equals(data.getId()) || !username.equals(data.getUsername())) {
            log.info("主体缓存与网关身份不一致: userId={}, userName={}, cachedId={}, cachedName={}",
                    userId, username, data == null ? null : data.getId(), data == null ? null : data.getUsername());
            return null;
        }
        if (!data.isEnabled() || !data.isAccountNonExpired()
                || !data.isCredentialsNonExpired() || !data.isAccountNonLocked()) {
            log.info("用户主体不可用: userId={}, userName={}", userId, username);
            return null;
        }
        return data;
    }
}
