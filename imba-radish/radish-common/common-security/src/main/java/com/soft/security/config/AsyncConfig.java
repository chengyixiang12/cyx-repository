package com.soft.security.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.security.task.DelegatingSecurityContextAsyncTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * 异步任务自动装配：使用虚拟线程作为 {@code @Async} 默认执行器。
 *
 * <p>虚拟线程由 JVM 统一调度，每个任务创建一个轻量级虚拟线程（~KB 级开销），
 * 无需池化复用，适合高并发、短生命周期异步任务。通过
 * {@link DelegatingSecurityContextAsyncTaskExecutor} 包装，确保 Spring Security
 * 上下文在异步线程间自动传递，避免子线程丢失用户身份。</p>
 *
 * <p>原 system 模块 {@code AsyncConfig} 上移到 common-security 并改为自动装配：
 * 使用 common-security 的业务服务无需各自声明异步执行器，消费方可用同名 Bean 覆盖。</p>
 *
 * @author cyx
 * @since 2024/11/30
 */
@AutoConfiguration
@EnableAsync
public class AsyncConfig {

    /**
     * 注册虚拟线程执行器 Bean（Bean 名为 {@code taskExecutor}，@Async 默认执行器）。
     */
    @Bean
    @ConditionalOnMissingBean(name = "taskExecutor")
    public Executor taskExecutor() {
        AsyncTaskExecutor executor = new TaskExecutorAdapter(Executors.newVirtualThreadPerTaskExecutor());
        return new DelegatingSecurityContextAsyncTaskExecutor(executor);
    }
}
