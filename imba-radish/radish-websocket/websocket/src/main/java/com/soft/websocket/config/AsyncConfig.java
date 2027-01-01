package com.soft.websocket.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.support.TaskExecutorAdapter;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * WS 服务异步执行器，供 radish-websocket 的 {@code SendPingAsync}（{@code @Async}）使用。
 *
 * <p>与单体 AsyncConfig 的差别：不做 SecurityContext 委托传递——本服务未引入 spring-security，
 * 身份在握手阶段写入 attributes，不依赖线程上下文。</p>
 *
 * @author cyx
 */
@Configuration
@EnableAsync
public class AsyncConfig implements AsyncConfigurer {

    @Bean
    public Executor taskExecutor() {
        AsyncTaskExecutor executor = new TaskExecutorAdapter(Executors.newVirtualThreadPerTaskExecutor());
        return executor;
    }

    @Override
    public Executor getAsyncExecutor() {
        return taskExecutor();
    }
}
