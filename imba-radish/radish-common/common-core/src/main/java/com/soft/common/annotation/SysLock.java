package com.soft.common.annotation;

import java.lang.annotation.*;

/**
 * @auther cyx
 *  全局锁注解
 * @date 2025/4/12 16:23
 **/

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface SysLock {

    /**
     * 唯一键
     * @return
     */
    String name();
}
