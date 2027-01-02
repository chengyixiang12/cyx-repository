package com.soft.common.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.cache.interceptor.SimpleCacheErrorHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.serializer.SerializationException;

/**
 * 缓存读失败自愈。
 *
 * <p>公共 {@code RedisAutoConfiguration} 的 JSON 序列化开启了 default typing，会把 {@code @class} 写进缓存值。
 * 一旦类改名/换包（如 {@code UserDTO} 历史包名变化）或缓存由旧版本进程写入，
 * 反序列化会抛 {@link SerializationException}，进而导致登录 500、网关身份头校验 401。
 *
 * <p>这里只对「读缓存时的反序列化失败」做自愈：清除脏 key 后把本次读取视为 cache miss，
 * 让 {@code @Cacheable} 回源查库并写入正确类型的新值；其它缓存异常仍按默认策略抛出，
 * 避免掩盖 Redis 连接故障。</p>
 *
 * @author cyx
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
public class CacheErrorHandlerConfig implements CachingConfigurer {

    private final CacheManager cacheManager;

    @Override
    public CacheManager cacheManager() {
        return cacheManager;
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new SimpleCacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException exception, Cache cache, Object key) {
                if (!isSerializationFailure(exception)) {
                    super.handleCacheGetError(exception, cache, key);
                    return;
                }
                log.warn("缓存反序列化失败，清除脏 key 并回源: cache={}, key={}, cause={}",
                        cache.getName(), key, exception.getMessage());
                try {
                    cache.evict(key);
                } catch (RuntimeException evictException) {
                    log.warn("清除脏缓存 key 失败: cache={}, key={}, cause={}",
                            cache.getName(), key, evictException.getMessage());
                }
            }
        };
    }

    private boolean isSerializationFailure(Throwable throwable) {
        Throwable current = throwable;
        while (current != null && current != current.getCause()) {
            if (current instanceof SerializationException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
