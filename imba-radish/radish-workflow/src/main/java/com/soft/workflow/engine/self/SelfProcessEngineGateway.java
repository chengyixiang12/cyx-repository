package com.soft.workflow.engine.self;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.soft.common.exception.GlobalException;
import com.soft.workflow.dsl.ProcessEngineGateway;
import com.soft.workflow.dsl.model.FlowDefinition;
import com.soft.workflow.dsl.model.FlowNode;
import com.soft.workflow.entity.WfFlowDefinition;
import com.soft.workflow.mapper.WfFlowDefinitionMapper;
import com.soft.workflow.engine.listener.FlowEventListenerInvoker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * 自研引擎的流程定义网关：流程目录页操作自有 DSL 定义的唯一入口。
 *
 * <p>版本模型：一个 flowCode 多条 WfFlowDefinition 记录，version 递增；
 * publish 会把同编码其它版本置为 9（失效），target 置为 1（已发布）。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SelfProcessEngineGateway implements ProcessEngineGateway {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_INVALID = 9;

    private final WfFlowDefinitionMapper definitionMapper;

    private final FlowEventListenerInvoker listenerInvoker;

    @Value("classpath:flow/default.json")
    private Resource defaultDslResource;

    @Override
    public String getName() {
        return SelfWorkflowEngine.ENGINE_NAME;
    }

    @Override
    public boolean isPublished(String flowCode) {
        return published(flowCode) != null;
    }

    @Override
    public EngineDefinitionView view(String flowCode) {
        WfFlowDefinition definition = published(flowCode);
        if (definition == null) {
            definition = latest(flowCode);
        }
        if (definition == null) {
            return null;
        }
        EngineDefinitionView view = new EngineDefinitionView();
        view.setDefinitionId(definition.getId());
        view.setFlowCode(definition.getFlowCode());
        view.setFlowName(definition.getFlowName());
        view.setVersion(definition.getVersion() == null ? null : String.valueOf(definition.getVersion()));
        view.setPublishStatus(definition.getPublishStatus());
        view.setActivityStatus(definition.getActivityStatus());
        view.setCategory(definition.getCategory());
        view.setFormPath(definition.getFormPath());
        try {
            FlowDefinition dsl = JSON.parseObject(definition.getDslJson(), FlowDefinition.class);
            view.setNodeCount(dsl == null || dsl.getNodes() == null ? 0 : dsl.getNodes().size());
        } catch (Exception e) {
            log.debug("读取定义[{}]节点数失败：{}", flowCode, e.toString());
        }
        return view;
    }

    @Override
    public boolean ensurePublished(String flowCode, String flowName) {
        if (isPublished(flowCode)) {
            return true;
        }
        WfFlowDefinition existing = latest(flowCode);
        if (existing != null && existing.getId() != null) {
            return doPublish(existing);
        }
        try {
            String template = new String(defaultDslResource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            JSONObject json = JSON.parseObject(template);
            json.put("code", flowCode);
            json.put("name", flowName == null || flowName.isBlank() ? flowCode : flowName);
            return importJson(flowCode, flowName, json.toJSONString()) != null && publishLatest(flowCode);
        } catch (Exception e) {
            throw new GlobalException("创建默认流程定义失败：" + e.getMessage(), e);
        }
    }

    @Override
    public boolean publishLatest(String flowCode) {
        WfFlowDefinition definition = latest(flowCode);
        if (definition == null) {
            throw new GlobalException("流程[" + flowCode + "]没有可发布的定义");
        }
        return doPublish(definition);
    }

    @Override
    public boolean unpublish(String flowCode) {
        WfFlowDefinition definition = published(flowCode);
        if (definition == null) {
            throw new GlobalException("流程[" + flowCode + "]没有已发布的定义");
        }
        definition.setPublishStatus(STATUS_DRAFT);
        return definitionMapper.updateById(definition) > 0;
    }

    @Override
    public boolean copy(String flowCode) {
        WfFlowDefinition source = current(flowCode);
        WfFlowDefinition copy = new WfFlowDefinition();
        copy.setFlowCode(source.getFlowCode());
        copy.setFlowName(source.getFlowName());
        copy.setVersion(nextVersion(flowCode));
        copy.setDslJson(source.getDslJson());
        copy.setPublishStatus(STATUS_DRAFT);
        copy.setActivityStatus(1);
        copy.setCategory(source.getCategory());
        copy.setFormPath(source.getFormPath());
        return definitionMapper.insert(copy) > 0;
    }

    @Override
    public String exportJson(String flowCode) {
        WfFlowDefinition definition = current(flowCode);
        return definition.getDslJson();
    }

    @Override
    public String latestJson(String flowCode) {
        WfFlowDefinition definition = latest(flowCode);
        if (definition == null) {
            throw new GlobalException("流程[" + flowCode + "]没有可编辑的定义");
        }
        return definition.getDslJson();
    }

    @Override
    public String importJson(String flowCode, String flowName, String definitionJson) {
        try {
            FlowDefinition dsl = JSON.parseObject(definitionJson, FlowDefinition.class);
            if (dsl == null || dsl.getNodes() == null || dsl.getNodes().isEmpty()) {
                throw new GlobalException("流程定义 JSON 缺少 nodes");
            }
            // 以目录为准覆盖编码/名称，防止导入串到别的流程
            dsl.setCode(flowCode);
            dsl.setName(flowName);
            WfFlowDefinition entity = new WfFlowDefinition();
            entity.setFlowCode(flowCode);
            entity.setFlowName(flowName);
            entity.setVersion(nextVersion(flowCode));
            entity.setDslJson(JSON.toJSONString(dsl));
            entity.setPublishStatus(STATUS_DRAFT);
            entity.setActivityStatus(1);
            entity.setCategory(dsl.getCategory());
            entity.setFormPath(dsl.getFormPath());
            definitionMapper.insert(entity);
            return String.valueOf(entity.getId());
        } catch (GlobalException e) {
            throw e;
        } catch (Exception e) {
            throw new GlobalException("流程定义 JSON 解析或导入失败：" + e.getMessage(), e);
        }
    }

    @Override
    public Long latestDefinitionId(String flowCode) {
        WfFlowDefinition definition = latest(flowCode);
        return definition == null ? null : definition.getId();
    }

    private boolean doPublish(WfFlowDefinition target) {
        // 发布前静态校验：Bean 名写错、审批节点没配办理人都在发布时暴露，
        // 而不是等线上发起/办理才发现（发起方已不再指定审批人）。
        validateListeners(target);
        validateAssignees(target);
        validateOutgoingEdges(target);
        List<WfFlowDefinition> all = definitionMapper.selectList(
                Wrappers.lambdaQuery(WfFlowDefinition.class)
                        .eq(WfFlowDefinition::getFlowCode, target.getFlowCode()));
        for (WfFlowDefinition item : all) {
            if (item.getId().equals(target.getId())) {
                item.setPublishStatus(STATUS_PUBLISHED);
                item.setActivityStatus(1);
            } else if (Integer.valueOf(STATUS_PUBLISHED).equals(item.getPublishStatus())) {
                item.setPublishStatus(STATUS_INVALID);
            }
        }
        return all.stream().filter(d -> target.getId().equals(d.getId()))
                .findFirst()
                .map(d -> {
                    boolean targetOk = definitionMapper.updateById(d) > 0;
                    // 同批次其它版本一并失效，避免出现多个已发布版本
                    all.stream().filter(i -> !i.getId().equals(d.getId()))
                            .forEach(definitionMapper::updateById);
                    return targetOk;
                }).orElse(false);
    }

    private WfFlowDefinition current(String flowCode) {
        WfFlowDefinition definition = published(flowCode);
        if (definition == null) {
            definition = latest(flowCode);
        }
        if (definition == null) {
            throw new GlobalException("流程[" + flowCode + "]没有对应的定义");
        }
        return definition;
    }

    private WfFlowDefinition published(String flowCode) {
        List<WfFlowDefinition> list = definitionMapper.selectList(
                Wrappers.lambdaQuery(WfFlowDefinition.class)
                        .eq(WfFlowDefinition::getFlowCode, flowCode)
                        .eq(WfFlowDefinition::getPublishStatus, STATUS_PUBLISHED));
        return list.isEmpty() ? null : list.getFirst();
    }

    private WfFlowDefinition latest(String flowCode) {
        List<WfFlowDefinition> list = definitionMapper.selectList(
                Wrappers.lambdaQuery(WfFlowDefinition.class)
                        .eq(WfFlowDefinition::getFlowCode, flowCode)
                        .orderByDesc(WfFlowDefinition::getVersion)
                        .orderByDesc(WfFlowDefinition::getId));
        return list.isEmpty() ? null : list.getFirst();
    }

    private Integer nextVersion(String flowCode) {
        WfFlowDefinition latest = latest(flowCode);
        return latest == null || latest.getVersion() == null ? 1 : latest.getVersion() + 1;
    }

    private void validateListeners(WfFlowDefinition definition) {
        try {
            listenerInvoker.validate(JSON.parseObject(definition.getDslJson(), FlowDefinition.class));
        } catch (GlobalException e) {
            throw e;
        } catch (Exception e) {
            // DSL 本身无法解析时不在这里拦，保持原有发布行为
            log.debug("流程[{}]监听器校验跳过：{}", definition.getFlowCode(), e.toString());
        }
    }

    /**
     * 发布前校验所有审批/会签节点都配置了办理人，且审批节点仅支持单人。
     *
     * <p>发起方已不再指定审批人，办理人完全来自节点 config.assignee。若不在此拦截，
     * 缺配置的流程能发布但发起时必然报「未解析到办理人」，问题被推迟到线上且难定位。</p>
     *
     * <p>审批节点按单人语义运行：多人办理人（role:{code} 角色全员、逗号分隔多用户）会生成多条
     * 独立待办、首人通过即推进且其余待办悬空，与「单人审批」直觉相悖。故发布时强制审批节点
     * 只能是单个用户（user:{id}）或单人规则（initiator/deptLeader）；多人场景应改用会签节点。</p>
     */
    private void validateAssignees(WfFlowDefinition definition) {
        FlowDefinition dsl;
        try {
            dsl = JSON.parseObject(definition.getDslJson(), FlowDefinition.class);
        } catch (Exception e) {
            // DSL 无法解析交给后续引擎报错，这里不重复拦
            log.debug("流程[{}]办理人校验跳过：DSL 解析失败 {}", definition.getFlowCode(), e.toString());
            return;
        }
        if (dsl == null || dsl.getNodes() == null) {
            return;
        }
        for (FlowNode node : dsl.getNodes()) {
            boolean taskNode = FlowNode.TYPE_APPROVAL.equals(node.getType())
                    || FlowNode.TYPE_COUNTERSIGN.equals(node.getType())
                    || FlowNode.TYPE_OR_SIGN.equals(node.getType());
            if (!taskNode) {
                continue;
            }
            Map<String, Object> config = node.getConfig();
            Object assignee = config == null ? null : config.get("assignee");
            String expr = assignee == null ? "" : String.valueOf(assignee).trim();
            if (expr.isBlank()) {
                throw new GlobalException("流程[" + definition.getFlowCode() + "]发布失败：审批节点「"
                        + node.getName() + "」（" + node.getId() + "）未配置办理人");
            }
            // 审批节点仅支持单人：禁止角色全员（role:code）与逗号多用户；会签/或签节点允许多人
            if (FlowNode.TYPE_APPROVAL.equals(node.getType())
                    && (expr.startsWith(AssigneeResolver.ROLE_PREFIX) || expr.contains(","))) {
                throw new GlobalException("流程[" + definition.getFlowCode() + "]发布失败：审批节点「"
                        + node.getName() + "」（" + node.getId()
                        + "）只能配置一个办理人，多人场景请改用会签或或签节点");
            }
        }
    }

    /**
     * 发布前校验审批/会签节点最多一条出边。
     *
     * <p>自研引擎对任务节点的每条出边都会各自推进一条分支（见 resolveNextTasks），
     * 普通审批节点连多条出边会被当成并行分叉，与「二选一」的直觉相悖、易画出语义错误的流程。
     * 分支需求应使用条件节点（排他）或并行网关（并行）。设计器已在连线处拦截，
     * 这里作为服务端兜底，防止导入 JSON 或历史数据绕过前端校验。</p>
     */
    private void validateOutgoingEdges(WfFlowDefinition definition) {
        FlowDefinition dsl;
        try {
            dsl = JSON.parseObject(definition.getDslJson(), FlowDefinition.class);
        } catch (Exception e) {
            log.debug("流程[{}]出边校验跳过：DSL 解析失败 {}", definition.getFlowCode(), e.toString());
            return;
        }
        if (dsl == null || dsl.getNodes() == null || dsl.getEdges() == null) {
            return;
        }
        for (FlowNode node : dsl.getNodes()) {
            boolean taskNode = FlowNode.TYPE_APPROVAL.equals(node.getType())
                    || FlowNode.TYPE_COUNTERSIGN.equals(node.getType())
                    || FlowNode.TYPE_OR_SIGN.equals(node.getType());
            if (!taskNode) {
                continue;
            }
            long outCount = dsl.getEdges().stream()
                    .filter(e -> node.getId().equals(e.getFrom()))
                    .count();
            if (outCount > 1) {
                throw new GlobalException("流程[" + definition.getFlowCode() + "]发布失败：审批节点「"
                        + node.getName() + "」（" + node.getId() + "）有 " + outCount
                        + " 条出边，审批/会签/或签节点最多只能有一条出边；分支请用条件节点或并行网关");
            }
        }
    }
}
