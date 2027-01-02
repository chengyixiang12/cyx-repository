package com.soft.common.aspect;

import com.soft.common.config.RadishLockProperty;
import com.soft.common.config.RadishLogProperty;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.RedisTemplate;

/**
 * 公共切面自动装配。
 *
 * <p>仅在消费方具备 AspectJ 时生效；依赖 Redis 的切面（{@link SysLockAspect} /
 * {@link AccessControlAspect}）额外要求存在 {@code RedisTemplate} Bean，
 * 无 Redis 的服务（如 business）只装配 {@link SysLogAspect}，不会因缺少 Bean 启动失败。</p>
 *
 * <p>切面在此通过 @Bean 注册而非组件扫描，避免与消费方扫描 {@code com.soft.common}
 * 产生重复 Bean，也保证 {@code @ConditionalOnBean} 在自动装配阶段可靠求值。</p>
 *
 * @author cyx
 */
@AutoConfiguration(afterName = {
        "com.soft.common.config.RedisAutoConfiguration",
        "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration"
})
@ConditionalOnClass(name = "org.aspectj.lang.annotation.Aspect")
public class AspectAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SysLogAspect sysLogAspect(ApplicationEventPublisher eventPublisher,
                                     RadishLogProperty radishLogProperty) {
        return new SysLogAspect(eventPublisher, radishLogProperty);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = "org.springframework.data.redis.core.RedisTemplate")
    static class RedisAspectConfiguration {

        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnBean(RedisTemplate.class)
        public SysLockAspect sysLockAspect(RedisTemplate<String, Object> redisTemplate,
                                           RadishLockProperty radishLockProperty) {
            return new SysLockAspect(redisTemplate, radishLockProperty);
        }

        @Bean
        @ConditionalOnMissingBean
        @ConditionalOnBean(RedisTemplate.class)
        public AccessControlAspect accessControlAspect(RedisTemplate<String, Object> redisTemplate) {
            return new AccessControlAspect(redisTemplate);
        }
    }
}
