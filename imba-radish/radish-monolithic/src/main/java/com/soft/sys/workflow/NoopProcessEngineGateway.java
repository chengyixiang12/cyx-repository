package com.soft.sys.workflow;

import com.soft.common.exception.GlobalException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * 内置线性引擎下的空实现：没有引擎定义表，也不提供发布能力。
 * 流程目录表在 noop 模式下依然可用，只是引擎状态列显示「未接入」。
 */
@Component
@ConditionalOnProperty(prefix = "radish.workflow", name = "engine", havingValue = "noop", matchIfMissing = true)
public class NoopProcessEngineGateway implements ProcessEngineGateway {

    @Override
    public String getName() {
        return "noop";
    }

    @Override
    public boolean isAvailable() {
        return false;
    }

    @Override
    public boolean isPublished(String flowCode) {
        return true;
    }

    @Override
    public EngineDefinitionView view(String flowCode) {
        return null;
    }

    private GlobalException unsupported() {
        return new GlobalException("当前使用内置线性引擎（noop），未接入流程定义发布能力；"
                + "请将 radish.workflow.engine 切换为 warm 后重试");
    }

    @Override
    public boolean ensurePublished(String flowCode, String flowName) {
        throw unsupported();
    }

    @Override
    public boolean publishLatest(String flowCode) {
        throw unsupported();
    }

    @Override
    public boolean unpublish(String flowCode) {
        throw unsupported();
    }

    @Override
    public boolean copy(String flowCode) {
        throw unsupported();
    }

    @Override
    public String exportJson(String flowCode) {
        throw unsupported();
    }

    @Override
    public String importJson(String flowCode, String flowName, String definitionJson) {
        throw unsupported();
    }
}
