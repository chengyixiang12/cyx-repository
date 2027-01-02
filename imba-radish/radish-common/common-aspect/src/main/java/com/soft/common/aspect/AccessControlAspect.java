package com.soft.common.aspect;

import com.soft.common.annotation.AccessControl;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.exception.GlobalException;
import com.soft.common.utils.CommonUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * 接口访问控制切面：拦截 {@link AccessControl} 注解方法，按「客户端 IP + key」
 * 在 Redis 中做时间窗口计数限流。
 *
 * <p>由 {@code AspectAutoConfiguration} 在存在 {@code RedisTemplate} 时注册为 Bean。</p>
 *
 * @author cyq
 * @date 2026/3/28
 * @description 接口访问控制界面
 */
@Aspect
@Slf4j
@Order(20)
public class AccessControlAspect {

    private final RedisTemplate<String, Object> redisTemplate;

    public AccessControlAspect(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    @Around("@annotation(accessControl)")
    public Object around(ProceedingJoinPoint joinPoint, AccessControl accessControl) throws Throwable {
        int interval = accessControl.interval();
        int times = accessControl.times();
        TimeUnit unit = accessControl.unit();
        HttpServletRequest servletRequest = ((ServletRequestAttributes)(Objects.requireNonNull(RequestContextHolder.getRequestAttributes()))).getRequest();
        String ip = CommonUtil.getIp(servletRequest);
        String key = accessControl.key();

        String redisKey = RedisKeyPrefix.ACCESS_CONTROL.getPrefix() + ip + key;
        redisTemplate.opsForValue().setIfAbsent(redisKey, 0, interval, unit);
        Long curTimes = redisTemplate.opsForValue().increment(redisKey);
        if (curTimes != null && curTimes <= times) {
            return joinPoint.proceed();
        } else {
            throw new GlobalException("已达访问上限，请稍候再试");
        }
    }
}
