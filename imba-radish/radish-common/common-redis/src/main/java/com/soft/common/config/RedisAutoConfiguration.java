package com.soft.common.config;

import com.soft.common.enums.RedisKeyPrefix;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.data.redis.health.DataRedisHealthIndicator;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;

/**
 * Redis 公共自动装配。
 *
 * <p>各服务只需引入 {@code spring-boot-starter-data-redis}（direct 依赖 common 库即可获得本配置），
 * 无需再各自复制 {@code RedisConfig}：统一 {@code RedisTemplate} 序列化方式、命令式健康检查与
 * Spring Cache 缓存管理器，保证网关 / system / websocket / business 读同一份 Redis 数据一致。</p>
 *
 * <p>通过 {@code AutoConfiguration.imports} 装配而非组件扫描：网关与 WS 刻意不扫
 * {@code com.soft.common}，仍能获得 {@code RedisTemplate}。所有 Bean 均为
 * {@code @ConditionalOnMissingBean}，使用方可按需覆盖；无 Redis starter 的模块自动跳过。</p>
 *
 * @author cyx
 */
@AutoConfiguration(beforeName = {
        "org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration",
        "org.springframework.boot.data.redis.autoconfigure.health.DataRedisHealthContributorAutoConfiguration",
        "org.springframework.boot.data.redis.autoconfigure.health.DataRedisReactiveHealthContributorAutoConfiguration",
        "org.springframework.boot.cache.autoconfigure.CacheAutoConfiguration"
})
@ConditionalOnClass(RedisConnectionFactory.class)
public class RedisAutoConfiguration {

    /**
     * 统一 JSON 序列化器：必须与各服务一致，否则读不到 {@code radish:token:*} 与
     * {@code radish:users::*} 的既有数据。{@code StringRedisTemplate} 由 Boot 自动配置提供。
     */
    @Bean
    @ConditionalOnMissingBean(name = "redisTemplate")
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        GenericJacksonJsonRedisSerializer serializer = createJsonSerializer();
        template.setValueSerializer(serializer);
        template.setHashValueSerializer(serializer);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        return template;
    }

    /**
     * 显式声明命令式 Redis 健康检查。
     * <p>Spring Boot 4 的 {@code DataRedisReactiveHealthContributorAutoConfiguration}（reactive 侧）
     * 与 {@code DataRedisHealthContributorAutoConfiguration}（命令式侧）的 bean 方法同名
     * {@code redisHealthContributor}，且命令式被声明为 after reactive：reactive 侧先注册后，
     * 命令式侧因 {@code @ConditionalOnMissingBean(names = "redisHealthContributor")} 让位；
     * 而 {@code ReactiveHealthIndicator} 并不是 {@code HealthContributor}，
     * 进不了 {@code HealthContributorRegistry}——表现为 {@code registry.getContributor("redis")}
     * 返回 null，监控页 Redis 永远显示「未启用」。此处手动注册命令式检查，两个自动配置都会让位。</p>
     */
    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(DataRedisHealthIndicator.class)
    static class RedisHealthConfiguration {

        @Bean
        @ConditionalOnMissingBean(name = "redisHealthIndicator")
        public DataRedisHealthIndicator redisHealthIndicator(RedisConnectionFactory connectionFactory) {
            return new DataRedisHealthIndicator(connectionFactory);
        }
    }

    /**
     * Spring Cache 缓存管理器：JSON 序列化（与 RedisTemplate 一致，避免 JDK 序列化跨版本不兼容），
     * 用户信息缓存 30 分钟 TTL；仅对开启 {@code @EnableCaching} 的服务生效。
     */
    @Configuration(proxyBeanMethods = false)
    static class RedisCacheManagerConfiguration {

        @Bean
        @ConditionalOnMissingBean(CacheManager.class)
        public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
            RedisCacheConfiguration userDetailsCacheConfig = RedisCacheConfiguration.defaultCacheConfig()
                    .serializeValuesWith(RedisSerializationContext.SerializationPair
                            .fromSerializer(createJsonSerializer()))
                    .entryTtl(Duration.ofMinutes(30));

            RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                    .serializeValuesWith(RedisSerializationContext.SerializationPair
                            .fromSerializer(createJsonSerializer()));

            return RedisCacheManager.builder(factory)
                    .withCacheConfiguration(RedisKeyPrefix.USER_INFO_CACHE_NAME, userDetailsCacheConfig)
                    .cacheDefaults(defaultConfig)
                    .transactionAware()
                    .build();
        }
    }

    /**
     * Spring Data Redis 4.0 起 {@code GenericJackson2JsonRedisSerializer} 已废弃，
     * 改用 Jackson 3 的 {@link GenericJacksonJsonRedisSerializer}。
     *
     * <p>开启 default typing 写入 {@code @class} 类型信息，保证
     * {@code RedisTemplate<String, Object>} 能反序列化回原始类型；该行为与旧序列化器一致。</p>
     */
    private static GenericJacksonJsonRedisSerializer createJsonSerializer() {
        return GenericJacksonJsonRedisSerializer.builder()
                .enableUnsafeDefaultTyping()
                .enableSpringCacheNullValueSupport()
                .build();
    }
}
