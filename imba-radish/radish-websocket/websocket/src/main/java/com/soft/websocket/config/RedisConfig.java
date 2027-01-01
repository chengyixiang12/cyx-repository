package com.soft.websocket.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJacksonJsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * WS 服务 Redis 配置。
 *
 * <p>序列化方式必须与 system 服务（单体的 RedisConfig）完全一致，否则读不到
 * {@code radish:token:*} 与 {@code radish:users::*} 的既有数据。
 * {@code StringRedisTemplate} 由 Spring Boot 自动配置提供，用于读取用户缓存的原始 JSON。</p>
 *
 * @author cyx
 */
@Configuration
public class RedisConfig {

    @Bean
    @ConditionalOnMissingBean(RedisTemplate.class)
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
     * Spring Data Redis 4.0 起 GenericJackson2JsonRedisSerializer 已废弃，改用 Jackson 3 版本；
     * 开启 default typing 写入类型信息，与单体行为一致。
     */
    private GenericJacksonJsonRedisSerializer createJsonSerializer() {
        return GenericJacksonJsonRedisSerializer.builder()
                .enableUnsafeDefaultTyping()
                .enableSpringCacheNullValueSupport()
                .build();
    }
}
