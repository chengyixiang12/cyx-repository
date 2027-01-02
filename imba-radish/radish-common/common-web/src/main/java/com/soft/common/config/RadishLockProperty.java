package com.soft.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 分布式锁配置（{@code radish.lock.*}）。
 *
 * <p>从 system 的 {@code RadishProperty} 拆出到公共模块，供 common-aspect 的
 * {@code SysLockAspect} 使用。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "radish.lock")
public class RadishLockProperty {

    /**
     * 锁过期时间（秒）
     */
    private Integer expire = 10;

    /**
     * 最大重试次数
     */
    private Integer maxRetry = 5;

    /**
     * 重试间隔时间（毫秒）
     */
    private Integer retryIntervalTime = 2000;
}
