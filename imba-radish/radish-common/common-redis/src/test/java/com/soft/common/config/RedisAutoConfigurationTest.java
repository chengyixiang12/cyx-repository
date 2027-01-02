package com.soft.common.config;

import com.soft.common.enums.RedisKeyPrefix;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 校验 Redis 公共自动装配与 Spring Boot 原生自动配置共存时的 Bean 唯一性与序列化一致性。
 */
class RedisAutoConfigurationTest {

    private static final RedisConnectionFactory CONNECTION_FACTORY = mock(RedisConnectionFactory.class);

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    RedisAutoConfiguration.class,
                    DataRedisAutoConfiguration.class))
            .withBean(RedisConnectionFactory.class, () -> CONNECTION_FACTORY);

    @Test
    void redisTemplateIsUniqueAndUsesJsonSerializer() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            // Boot 自带的 stringRedisTemplate 是 RedisTemplate<String, String> 子类，按 Bean 名区分
            assertThat(context.getBeansOfType(RedisTemplate.class).keySet())
                    .containsExactlyInAnyOrder("redisTemplate", "stringRedisTemplate");
            RedisTemplate<?, ?> template = context.getBean("redisTemplate", RedisTemplate.class);
            assertThat(template.getKeySerializer()).isInstanceOf(StringRedisSerializer.class);
            assertThat(template.getHashKeySerializer()).isInstanceOf(StringRedisSerializer.class);
            assertThat(template.getValueSerializer()).isInstanceOf(GenericJacksonJsonRedisSerializer.class);
            assertThat(template.getHashValueSerializer()).isInstanceOf(GenericJacksonJsonRedisSerializer.class);
        });
    }

    @Test
    void healthIndicatorAndCacheManagerAreRegistered() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasBean("redisHealthIndicator");
            assertThat(context.getBean("cacheManager")).isInstanceOf(RedisCacheManager.class);
            RedisCacheManager cacheManager = context.getBean(RedisCacheManager.class);
            // .transactionAware() 会包一层 TransactionAwareCacheDecorator
            assertThat(cacheManager.getCache(RedisKeyPrefix.SYSTEM_CONFIG_CACHE_NAME)).isNotNull();
        });
    }

    @Test
    void customNamedRedisTemplateTakesPrecedence() {
        contextRunner
                .withBean("redisTemplate", RedisTemplate.class, () -> {
                    RedisTemplate<String, Object> custom = new RedisTemplate<>();
                    custom.setConnectionFactory(CONNECTION_FACTORY);
                    return custom;
                })
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBeansOfType(RedisTemplate.class).keySet())
                            .containsExactlyInAnyOrder("redisTemplate", "stringRedisTemplate");
                    assertThat(context.getBean("redisTemplate", RedisTemplate.class).getValueSerializer())
                            .isNotInstanceOf(GenericJacksonJsonRedisSerializer.class);
                });
    }
}
