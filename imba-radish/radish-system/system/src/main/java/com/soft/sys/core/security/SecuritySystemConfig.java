package com.soft.sys.core.security;

import com.soft.security.api.PrincipalResolver;
import com.soft.security.redis.RedisPrincipalResolver;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;

/**
 * system 主体解析装配：复用公共只读 Redis 解析器，请求鉴权不回源用户库。
 *
 * <p>{@code UsersDetailServiceImpl} 只在登录认证成功后预热主体缓存，
 * 不参与请求鉴权；缓存缺失时直接 401，由登录流程重新写入。</p>
 *
 * @author cyx
 */
@Configuration(proxyBeanMethods = false)
public class SecuritySystemConfig {

    @Bean
    public PrincipalResolver redisPrincipalResolver(StringRedisTemplate stringRedisTemplate) {
        return new RedisPrincipalResolver(stringRedisTemplate);
    }
}
