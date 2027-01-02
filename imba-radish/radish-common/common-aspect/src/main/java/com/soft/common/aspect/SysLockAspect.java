package com.soft.common.aspect;

import com.soft.common.annotation.SysLock;
import com.soft.common.config.RadishLockProperty;
import com.soft.common.constants.BaseConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.enums.ResultEnum;
import com.soft.common.exception.GlobalException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 全局锁切面：拦截 {@link SysLock} 注解方法，基于 Redis SETNX 实现可重试分布式锁。
 *
 * <p>由 {@code AspectAutoConfiguration} 在存在 {@code RedisTemplate} 时注册为 Bean。</p>
 *
 * @auther cyx
 *  全局锁
 * @date 2025/4/12 16:32
 **/
@Aspect
@Slf4j
@Order(1)
@RequiredArgsConstructor
public class SysLockAspect {

    private final RedisTemplate<String, Object> redisTemplate;

    private final RadishLockProperty radishLockProperty;

    @Around("@annotation(sysLock)")
    public Object around(ProceedingJoinPoint joinPoint, SysLock sysLock) throws Throwable {
        String key = sysLock.name();
        int retryCount = BaseConstant.INTEGER_INIT_VAL;
        String lockFlag = UUID.randomUUID().toString().replace("-", "");
        boolean locked = false;
        try {
            while (retryCount < radishLockProperty.getMaxRetry()) {
                Boolean success = redisTemplate.opsForValue().setIfAbsent(
                        RedisKeyPrefix.LOCK_KEY.getPrefix() + key, lockFlag,
                        radishLockProperty.getExpire(), TimeUnit.SECONDS);
                if (Boolean.TRUE.equals(success)) {
                    locked = true;
                    break;
                }
                retryCount++;
                TimeUnit.MILLISECONDS.sleep(radishLockProperty.getRetryIntervalTime());
            }

            if (!locked) {
                throw new GlobalException(ResultEnum.RATE_LIMIT.getMessage());
            }

            return joinPoint.proceed();

        } finally {
            // 释放锁时确保是当前线程加的锁
            if (locked && lockFlag.equals(redisTemplate.opsForValue().get(RedisKeyPrefix.LOCK_KEY.getPrefix() + key))) {
                redisTemplate.delete(RedisKeyPrefix.LOCK_KEY.getPrefix() + key);
            }
        }
    }

}
