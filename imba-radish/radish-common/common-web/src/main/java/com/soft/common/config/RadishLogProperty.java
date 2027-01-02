package com.soft.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 操作日志配置（{@code radish.log.*}）。
 *
 * <p>从 system 的 {@code RadishProperty} 拆出到公共模块：SysLogAspect 已迁至
 * common-aspect，system 的 LoginLogFilter 也读取同一配置。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "radish.log")
public class RadishLogProperty {

    /**
     * 是否开启日志记录
     */
    private Boolean enable = true;

    /**
     * 日志位置（logback-spring.xml 通过 Spring 环境读取）
     */
    private String location;
}
