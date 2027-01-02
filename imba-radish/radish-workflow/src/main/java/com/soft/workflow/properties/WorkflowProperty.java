package com.soft.workflow.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 工作流配置（{@code radish.workflow.*}）。
 *
 * <p>从 system 的 {@code RadishProperty} 拆出随工作流模块一起迁移，配置键保持不变。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "radish.workflow")
public class WorkflowProperty {

    /**
     * 工作流通知邮件主题
     */
    private String topic;

    /**
     * 工作流是否发送邮箱
     */
    private Boolean emailEnable = false;
}
