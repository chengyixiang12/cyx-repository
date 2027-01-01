package com.soft.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * WebClient 超时与连接池配置（前缀 {@code web-client}）。
 *
 * <p>所有字段均带默认值，使用方未配置时也能直接启动；按需在各自 Nacos / application.yml 中覆盖。
 * 由 {@link WebClientConfig} 消费，服务于外部第三方 HTTP 调用，与模块间声明式调用无关。</p>
 *
 * @author cyq
 * @date 2026/3/26
 */
@Component
@Data
@ConfigurationProperties(prefix = "web-client")
public class WebClientProperty {

    /**
     * 响应超时；单位：秒
     */
    private Long responseTimeout = 10L;

    /**
     * 连接超时；单位：毫秒
     */
    private Integer connectTimeout = 3000;

    /**
     * 响应体最大缓冲大小；单位 MB，默认 10。
     */
    private Integer maxInMemorySize = 10;

    /**
     * 连接池
     */
    private Pool pool = new Pool();

    @Data
    public static class Pool {

        /**
         * 最大连接数
         */
        private Integer maxConnection = 50;

        /**
         * 获取连接超时时间（秒）
         */
        private Long pendingAcquireTimeout = 5L;

        /**
         * 连接空闲最大时间（秒）
         */
        private Long maxIdleTime = 300L;

        /**
         * 连接最大存活时间（秒）
         */
        private Long maxLifeTime = 1200L;

        /**
         * 后台清理间隔（秒）
         */
        private Long evictInBackground = 120L;
    }
}
