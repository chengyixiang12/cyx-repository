package com.soft.sys.quartz.annotation;

import org.springframework.stereotype.Component;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 标识一个可被 Quartz 调度的作业执行类。
 * 带 {@link Component} 元注解，标注后即由 Spring 容器管理，启动时自动注册到内存白名单。
 * 被标注的类必须实现 {@link org.quartz.Job} 且保持无状态（Quartz 执行的是 Spring 单例）。
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Component
public @interface QuartzJob {

    /**
     * 唯一且稳定的任务执行类标识，存入 sys_schedule_job.job_class，不用展示名当 key
     */
    String code();

    /**
     * 页面下拉框展示名称
     */
    String name();

    /**
     * 功能说明
     */
    String description() default "";
}
