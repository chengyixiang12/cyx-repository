package com.soft.workflow.engine.self;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.soft.common.exception.GlobalException;
import com.soft.workflow.entity.WfInstance;
import com.soft.workflow.entity.WfTask;
import com.soft.workflow.enums.WorkflowTaskActionEnum;
import com.soft.workflow.engine.WorkflowEngine;
import com.soft.workflow.entity.WfEngineRuntime;
import com.soft.workflow.entity.WfFlowDefinition;
import com.soft.workflow.mapper.WfEngineRuntimeMapper;
import com.soft.workflow.mapper.WfFlowDefinitionMapper;
import com.soft.workflow.dsl.listener.FlowEventContext;
import com.soft.workflow.dsl.listener.FlowEventType;
import com.soft.workflow.dsl.model.FlowDefinition;
import com.soft.workflow.dsl.model.FlowEdge;
import com.soft.workflow.dsl.model.FlowNode;
import com.soft.workflow.engine.listener.FlowEventListenerInvoker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 自研工作流执行引擎。
 *
 * <p>按自有 DSL 图推进流程：从 start 节点出发，经 condition 节点按表达式选边，
 * 到达 approval/countersign/orSign 节点生成待办，parallel 节点按出边分叉派发。
 * 运行时游标、已走路径与并行状态存 wf_engine_runtime，业务事实
 * （wf_instance/wf_task/wf_record）仍由门面层持有。</p>
 *
 * <h3>并行汇聚</h3>
 * <p>parallel 节点入边大于 1 时按汇聚点处理：每个分支推进到该节点时只登记自己的来源节点，
 * 未凑齐全部入边则返回 {@link Resolution#waiting()}（实例保持运行、不产生待办）；
 * 最后一个分支到达后清空登记并继续向下游推进。登记表放在运行时变量
 * {@code __joinArrivals} 中，形如 {@code {joinNodeId: [上游节点id...]}}，
 * 因此同一实例多次经过同一汇聚点（重跑/驳回后重走）不会互相污染。</p>
 *
 * <h3>驳回</h3>
 * <p>驳回不再直接终止实例：优先回退到调用方指定的 {@code targetNodeKey}，
 * 未指定则回退到已走路径中最近的一个任务节点；两者都取不到时（当前已是第一个审批节点）
 * 返回 finished，由门面层落终止状态。回退会截断已走路径并清空并行到达登记，
 * 避免旧分支的到达记录让汇聚点提前放行。</p>
 *
 * <p>办理人取节点 config.assignee 表达式（user/role/deptLeader/initiator），发布流程时
 * 强制校验所有任务节点均已配置，发起方不再指定审批人。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SelfWorkflowEngine implements WorkflowEngine {

    public static final String ENGINE_NAME = "self";

    /** 并行汇聚到达登记的变量名 */
    private static final String VAR_JOIN_ARRIVALS = "__joinArrivals";

    /**
     * 节点监听配置未写 event 时的默认事件。
     *
     * <p>必须固定为“到达节点”，不能取“当前正在触发的事件”——否则同一份配置会在
     * node_enter 和 node_leave 各触发一次。</p>
     */
    private static final String DEFAULT_NODE_EVENT = FlowEventType.NODE_ENTER.getCode();

    /** 连线监听配置未写 event 时的默认事件 */
    private static final String DEFAULT_EDGE_EVENT = FlowEventType.EDGE_TAKEN.getCode();

    private static final int RUNTIME_RUNNING = 1;

    private static final int RUNTIME_FINISHED = 2;

    private final WfFlowDefinitionMapper definitionMapper;

    private final WfEngineRuntimeMapper runtimeMapper;

    private final AssigneeResolver assigneeResolver;

    private final FlowExpressionEvaluator expressionEvaluator;

    private final FlowEventListenerInvoker listenerInvoker;

    @Override
    public String getName() {
        return ENGINE_NAME;
    }

    @Override
    public Resolution resolveFirstTasks(WfInstance instance) {
        WfFlowDefinition definition = requirePublished(instance.getProcessKey());
        FlowDefinition dsl = parseDsl(definition);

        FlowNode start = dsl.startNode();
        if (start == null) {
            throw new GlobalException("流程定义[" + instance.getProcessKey() + "]缺少开始节点");
        }

        JSONObject variables = buildVariables(instance);
        WfEngineRuntime runtime = new WfEngineRuntime();
        runtime.setInstanceId(instance.getId());
        runtime.setDefinitionId(definition.getId());
        runtime.setVariablesJson(variables.toJSONString());
        runtime.setStatus(RUNTIME_RUNNING);
        runtime.setVisitedPath("");
        runtimeMapper.insert(runtime);

        Resolution resolution = advance(dsl, start.getId(), start.getId(), runtime, 0);
        applyRuntimeStatus(runtime, resolution);
        persistRuntime(runtime);
        return resolution;
    }

    @Override
    public Resolution resolveNextTasks(WfInstance instance, WfTask handledTask, WorkflowTaskActionEnum action,
                                       String targetNodeKey) {
        WfEngineRuntime runtime = requireRuntime(instance);
        WfFlowDefinition definition = definitionMapper.selectById(runtime.getDefinitionId());
        if (definition == null) {
            throw new GlobalException("流程实例绑定的定义已不存在，无法继续办理");
        }
        FlowDefinition dsl = parseDsl(definition);

        // 先把本次动作写进变量：监听器在 node_leave 里读 lastAction/lastComment 才是本次的值
        JSONObject variables = variables(runtime);
        variables.put("lastAction", action.getCode());
        variables.put("lastComment", handledTask.getComment());
        runtime.setVariablesJson(variables.toJSONString());

        // 通过/驳回都会离开当前节点；转办只是换人，不算离开
        if (action == WorkflowTaskActionEnum.APPROVE || action == WorkflowTaskActionEnum.REJECT) {
            fireNodeLeave(runtime, dsl, handledTask, action);
        }

        if (action == WorkflowTaskActionEnum.REJECT) {
            return reject(dsl, runtime, handledTask, targetNodeKey);
        }
        if (action != WorkflowTaskActionEnum.APPROVE) {
            // 转办只换办理人，节点不推进
            return Resolution.of(Collections.emptyList());
        }

        String fromNodeId = handledTask.getTaskKey();
        List<FlowEdge> nextEdges = outgoing(dsl, fromNodeId);
        if (nextEdges.isEmpty()) {
            runtime.setStatus(RUNTIME_FINISHED);
            persistRuntime(runtime);
            return Resolution.finished();
        }

        List<NextTask> tasks = new ArrayList<>();
        boolean anyBranchFinished = false;
        int cursorOffset = offsetOf(handledTask);
        for (FlowEdge edge : nextEdges) {
            Resolution branch = advance(dsl, fromNodeId, edge.getTo(), runtime, cursorOffset);
            if (branch.isFinished()) {
                anyBranchFinished = true;
                continue;
            }
            tasks.addAll(branch.getTasks());
            cursorOffset += branch.getTasks().size();
        }

        Resolution resolution;
        if (!tasks.isEmpty()) {
            resolution = Resolution.of(tasks);
        } else if (anyBranchFinished) {
            // 单出边的终点分支：没有后续任务即视为流程结束
            resolution = Resolution.finished();
        } else {
            // 所有出边都在并行汇聚点等待，实例继续运行
            resolution = Resolution.waiting();
        }
        applyRuntimeStatus(runtime, resolution);
        persistRuntime(runtime);
        return resolution;
    }

    @Override
    public MultiApproveConfig getMultiApproveConfig(WfInstance instance, String taskKey) {
        WfEngineRuntime runtime = requireRuntime(instance);
        WfFlowDefinition definition = definitionMapper.selectById(runtime.getDefinitionId());
        if (definition == null) {
            return null;
        }
        FlowDefinition dsl = parseDsl(definition);
        FlowNode node = dsl.node(taskKey);
        if (node == null) {
            return null;
        }
        MultiApproveConfig config = new MultiApproveConfig();
        if (FlowNode.TYPE_COUNTERSIGN.equals(node.getType())) {
            config.setCountersign(true);
            Object ratio = node.getConfig() == null ? null : node.getConfig().get("approveRatio");
            if (ratio instanceof Number number) {
                int value = number.intValue();
                config.setApproveRatio(value >= 1 && value <= 100 ? value : 100);
            }
            return config;
        }
        if (FlowNode.TYPE_OR_SIGN.equals(node.getType())) {
            config.setOrSign(true);
            return config;
        }
        return null;
    }

    /**
     * 驳回：回退到目标节点并重新派发待办。
     *
     * @param targetNodeKey 调用方指定的目标节点；为空则退回上一个任务节点
     */
    private Resolution reject(FlowDefinition dsl, WfEngineRuntime runtime, WfTask handledTask, String targetNodeKey) {
        String currentKey = handledTask.getTaskKey();
        String target = targetNodeKey;
        if (target == null || target.isBlank()) {
            target = previousTaskNode(dsl, runtime, currentKey);
        }
        if (target == null) {
            // 已是首个任务节点，没有可退回的审批节点：终止流程（回到发起人重新发起）
            runtime.setStatus(RUNTIME_FINISHED);
            persistRuntime(runtime);
            return Resolution.finished();
        }
        if (target.equals(currentKey)) {
            throw new GlobalException("驳回目标不能是当前节点");
        }
        FlowNode targetNode = dsl.node(target);
        if (targetNode == null || !isTaskNode(targetNode)) {
            throw new GlobalException("驳回目标节点不存在或不是审批节点：" + target);
        }
        // 目标必须排在本节点之前：并行分支的兄弟节点可能已"到达"但尚未办理，不能作为退回目标
        List<String> path = pathOf(runtime.getVisitedPath());
        int currentIndex = path.lastIndexOf(currentKey);
        int targetIndex = path.lastIndexOf(target);
        if (targetIndex < 0 || (currentIndex >= 0 && targetIndex > currentIndex)) {
            throw new GlobalException("驳回目标节点不在当前节点之前：" + target);
        }

        JSONObject variables = variables(runtime);
        // 并行状态作废：旧分支的到达登记若留着，重走时汇聚点会提前放行
        variables.remove(VAR_JOIN_ARRIVALS);
        variables.put("lastAction", WorkflowTaskActionEnum.REJECT.getCode());
        variables.put("lastComment", handledTask.getComment());
        runtime.setVariablesJson(variables.toJSONString());
        runtime.setStatus(RUNTIME_RUNNING);
        runtime.setCurrentNodeId(target);
        runtime.setVisitedPath(truncateVisited(runtime.getVisitedPath(), target));

        List<NextTask> tasks = buildRejectTasks(targetNode, runtime, handledTask);
        persistRuntime(runtime);
        return Resolution.of(tasks);
    }

    /**
     * 从指定节点沿出边推进，直到生成任务节点、走到结束，或在汇聚点等待。
     *
     * @param fromNodeId 进入 nodeId 的上游节点，用于并行汇聚判定到达来源
     * @param nodeId     当前节点
     * @param offset     已消耗的节点序号，用于生成任务序号
     */
    private Resolution advance(FlowDefinition dsl, String fromNodeId, String nodeId, WfEngineRuntime runtime,
                               int offset) {
        // 防环：单次推进最多 100 步
        Guard guard = new Guard();
        String from = fromNodeId;
        String cursor = nodeId;
        while (cursor != null) {
            guard.step();
            FlowNode node = dsl.node(cursor);
            if (node == null) {
                throw new GlobalException("流程定义引用了不存在的节点：" + cursor);
            }

            // 进入节点前先抛"连线被选中"：条件是选边时才判定的，顺序必须是
            // 上游节点 enter → 连线 taken → 下游节点 enter
            if (from != null) {
                FlowEdge taken = edgeBetween(dsl, from, cursor);
                if (taken != null) {
                    fireEdgeTaken(dsl, runtime, taken);
                }
            }

            if (isJoin(dsl, node)) {
                if (!arrive(runtime, dsl, cursor, from)) {
                    return Resolution.waiting();
                }
                // 本轮已处理汇聚，落到下方按普通节点继续（复合网关可继续分叉）
            }
            markVisited(runtime, cursor);

            // 任务节点先解析办理人再抛事件，监听器才知道这一节点派给了谁
            if (isTaskNode(node)) {
                runtime.setCurrentNodeId(cursor);
                List<NextTask> tasks = buildTasks(dsl, node, runtime, offset);
                fireNodeEnter(runtime, node, tasks.stream().map(NextTask::getAssigneeId).filter(Objects::nonNull).toList());
                return Resolution.of(tasks);
            }

            fireNodeEnter(runtime, node, null);

            switch (node.getType()) {
                case FlowNode.TYPE_END -> {
                    return Resolution.finished();
                }
                case FlowNode.TYPE_CONDITION -> {
                    String next = pickConditionNext(dsl, node, runtime);
                    if (next == null) {
                        return Resolution.finished();
                    }
                    from = cursor;
                    cursor = next;
                    continue;
                }
                case FlowNode.TYPE_PARALLEL -> {
                    runtime.setCurrentNodeId(cursor);
                    List<FlowEdge> outs = outgoing(dsl, cursor);
                    if (outs.isEmpty()) {
                        return Resolution.finished();
                    }
                    List<NextTask> all = new ArrayList<>();
                    boolean allFinished = true;
                    int childOffset = offset;
                    for (FlowEdge edge : outs) {
                        Resolution branch = advance(dsl, cursor, edge.getTo(), runtime, childOffset);
                        if (branch.isFinished()) {
                            continue;
                        }
                        allFinished = false;
                        all.addAll(branch.getTasks());
                        childOffset += branch.getTasks().size();
                    }
                    if (allFinished) {
                        return Resolution.finished();
                    }
                    // 所有分支都停在汇聚点等待时，本节点同样没有待办产生
                    return all.isEmpty() ? Resolution.waiting() : Resolution.of(all);
                }
                case FlowNode.TYPE_START -> {
                    String next = firstOutgoing(dsl, cursor);
                    if (next == null) {
                        return Resolution.finished();
                    }
                    from = cursor;
                    cursor = next;
                    continue;
                }
                default -> throw new GlobalException("不支持的节点类型：" + node.getType());
            }
        }
        return Resolution.finished();
    }

    /**
     * 并行汇聚：登记当前分支已到达。
     *
     * @return true 表示所有入边分支均已到达，可以继续向下游推进
     */
    private boolean arrive(WfEngineRuntime runtime, FlowDefinition dsl, String joinNodeId, String fromNodeId) {
        JSONObject variables = variables(runtime);
        JSONObject arrivals = variables.getJSONObject(VAR_JOIN_ARRIVALS);
        if (arrivals == null) {
            arrivals = new JSONObject();
        }
        JSONArray reached = arrivals.getJSONArray(joinNodeId);
        if (reached == null) {
            reached = new JSONArray();
        }
        if (fromNodeId != null && !reached.contains(fromNodeId)) {
            reached.add(fromNodeId);
        }
        int required = incoming(dsl, joinNodeId).size();
        boolean ready = reached.size() >= required;
        if (ready) {
            // 清空登记，允许同一个汇聚点在驳回重走后再次使用
            arrivals.remove(joinNodeId);
        } else {
            arrivals.put(joinNodeId, reached);
        }
        variables.put(VAR_JOIN_ARRIVALS, arrivals);
        runtime.setVariablesJson(variables.toJSONString());
        runtime.setCurrentNodeId(joinNodeId);
        log.debug("并行汇聚[{}] 已到达 {} / 需要 {}", joinNodeId, reached.size(), required);
        return ready;
    }

    /**
     * 为任务节点生成待办。办理人来自节点 config.assignee 表达式，发布时已校验必填。
     */
    private List<NextTask> buildTasks(FlowDefinition dsl, FlowNode node, WfEngineRuntime runtime, int offset) {
        List<Long> assignees = assigneeResolver.resolve(node, currentInstanceFor(runtime));
        if (assignees.isEmpty()) {
            throw new GlobalException("节点「" + node.getName() + "」未解析到办理人，请检查节点办理人配置（角色下需有启用用户）");
        }
        List<NextTask> tasks = new ArrayList<>();
        for (int i = 0; i < assignees.size(); i++) {
            NextTask task = new NextTask();
            task.setNodeOrder(offset + i + 1);
            task.setTaskKey(node.getId());
            task.setTaskName(node.getName());
            task.setAssigneeId(assignees.get(i));
            tasks.add(task);
        }
        return tasks;
    }

    /**
     * 驳回后重新派发目标节点待办。
     *
     * <p>节点办理人发布时已强制校验；此处仍保留解析为空时留空、由门面层按历史
     * 办理人补齐的防御逻辑，兼容历史数据或角色下用户被停用的情况。</p>
     */
    private List<NextTask> buildRejectTasks(FlowNode node, WfEngineRuntime runtime, WfTask handledTask) {
        List<Long> assignees = assigneeResolver.resolve(node, currentInstanceFor(runtime));
        int baseOrder = handledTask.getNodeOrder() == null ? 1 : handledTask.getNodeOrder();
        if (assignees.isEmpty()) {
            NextTask task = new NextTask();
            task.setNodeOrder(baseOrder);
            task.setTaskKey(node.getId());
            task.setTaskName(node.getName());
            return List.of(task);
        }
        List<NextTask> tasks = new ArrayList<>();
        for (int i = 0; i < assignees.size(); i++) {
            NextTask task = new NextTask();
            task.setNodeOrder(baseOrder + i);
            task.setTaskKey(node.getId());
            task.setTaskName(node.getName());
            task.setAssigneeId(assignees.get(i));
            tasks.add(task);
        }
        return tasks;
    }

    /**
     * 办理人解析需要一个 WfInstance（读取发起人）；运行时只存了变量快照，
     * 这里用变量里的 createBy 造一个最小实例。assigneeResolver 只读 createBy，足够。
     */
    private WfInstance currentInstanceFor(WfEngineRuntime runtime) {
        JSONObject variables = variables(runtime);
        WfInstance instance = new WfInstance();
        Object createBy = variables.get("createBy");
        if (createBy instanceof Number n) {
            instance.setCreateBy(n.longValue());
        } else if (createBy != null) {
            try {
                instance.setCreateBy(Long.valueOf(String.valueOf(createBy)));
            } catch (NumberFormatException ignored) {
                // 无发起人时 deptLeader/initiator 表达式解析为空，属预期分支
            }
        }
        return instance;
    }

    private String pickConditionNext(FlowDefinition dsl, FlowNode node, WfEngineRuntime runtime) {
        JSONObject variables = variables(runtime);
        List<FlowEdge> edges = outgoing(dsl, node.getId());
        String defaultTarget = null;
        for (FlowEdge edge : edges) {
            if (Boolean.TRUE.equals(edge.getDefaultBranch())) {
                defaultTarget = edge.getTo();
            }
        }
        for (FlowEdge edge : edges) {
            if (Boolean.TRUE.equals(edge.getDefaultBranch())) {
                continue;
            }
            if (expressionEvaluator.evaluate(edge.getCondition(), variables)) {
                return edge.getTo();
            }
        }
        return defaultTarget;
    }

    /** 入边大于 1 的并行网关按汇聚点处理 */
    private boolean isJoin(FlowDefinition dsl, FlowNode node) {
        return FlowNode.TYPE_PARALLEL.equals(node.getType()) && incoming(dsl, node.getId()).size() > 1;
    }

    private List<FlowEdge> incoming(FlowDefinition dsl, String nodeId) {
        return dsl.getEdges().stream().filter(e -> nodeId.equals(e.getTo())).toList();
    }

    private List<FlowEdge> outgoing(FlowDefinition dsl, String nodeId) {
        return dsl.getEdges().stream().filter(e -> nodeId.equals(e.getFrom())).toList();
    }

    private String firstOutgoing(FlowDefinition dsl, String nodeId) {
        return outgoing(dsl, nodeId).stream().findFirst().map(FlowEdge::getTo).orElse(null);
    }

    private boolean isTaskNode(FlowNode node) {
        return FlowNode.TYPE_APPROVAL.equals(node.getType())
                || FlowNode.TYPE_COUNTERSIGN.equals(node.getType())
                || FlowNode.TYPE_OR_SIGN.equals(node.getType());
    }

    /**
     * 已走路径中当前节点之前、最近的一个任务节点。
     *
     * <p>只向前看是必要的：并行分叉时兄弟分支也会被记录为"到达"，
     * 但它们尚未办理，退回它们等于把任务派回一个还没走过审批的节点。</p>
     */
    private String previousTaskNode(FlowDefinition dsl, WfEngineRuntime runtime, String currentKey) {
        List<String> path = pathOf(runtime.getVisitedPath());
        int currentIndex = path.lastIndexOf(currentKey);
        int limit = currentIndex < 0 ? path.size() : currentIndex;
        for (int i = limit - 1; i >= 0; i--) {
            String id = path.get(i);
            if (id.isEmpty() || id.equals(currentKey)) {
                continue;
            }
            FlowNode node = dsl.node(id);
            if (node != null && isTaskNode(node)) {
                return id;
            }
        }
        return null;
    }

    private List<String> pathOf(String visitedPath) {
        if (visitedPath == null || visitedPath.isBlank()) {
            return Collections.emptyList();
        }
        List<String> ids = new ArrayList<>();
        for (String id : visitedPath.split(",")) {
            String trimmed = id.trim();
            if (!trimmed.isEmpty()) {
                ids.add(trimmed);
            }
        }
        return ids;
    }

    /** 截断已走路径到目标节点（含），保证后续驳回仍能在正确范围内定位 */
    private String truncateVisited(String visitedPath, String target) {
        if (visitedPath == null || visitedPath.isBlank()) {
            return target;
        }
        List<String> ids = new ArrayList<>(Arrays.asList(visitedPath.split(",")));
        int index = ids.lastIndexOf(target);
        if (index < 0) {
            ids.add(target);
            return String.join(",", ids);
        }
        return String.join(",", ids.subList(0, index + 1));
    }

    private void markVisited(WfEngineRuntime runtime, String nodeId) {
        Set<String> visited = new LinkedHashSet<>();
        if (runtime.getVisitedPath() != null && !runtime.getVisitedPath().isBlank()) {
            Collections.addAll(visited, runtime.getVisitedPath().split(","));
        }
        visited.add(nodeId);
        runtime.setVisitedPath(String.join(",", visited));
    }

    private JSONObject buildVariables(WfInstance instance) {
        JSONObject variables = new JSONObject();
        variables.put("businessKey", instance.getBusinessKey());
        variables.put("createBy", instance.getCreateBy());
        variables.put("processKey", instance.getProcessKey());
        // 实例元信息一并入库：监听器与条件表达式都能直接用，不必回查 wf_instance
        variables.put("instanceId", instance.getId());
        variables.put("processName", instance.getProcessName());
        variables.put("title", instance.getTitle());
        return variables;
    }

    private JSONObject variables(WfEngineRuntime runtime) {
        String json = runtime.getVariablesJson();
        if (json == null || json.isBlank()) {
            return new JSONObject();
        }
        JSONObject parsed = JSON.parseObject(json);
        return parsed == null ? new JSONObject() : parsed;
    }

    /** 已消耗的节点序号：取已办任务序号，缺失时回到 0 */
    private int offsetOf(WfTask task) {
        return task.getNodeOrder() == null ? 0 : task.getNodeOrder();
    }

    private WfEngineRuntime requireRuntime(WfInstance instance) {
        WfEngineRuntime runtime = runtimeMapper.selectOne(
                Wrappers.lambdaQuery(WfEngineRuntime.class)
                        .eq(WfEngineRuntime::getInstanceId, instance.getId()));
        if (runtime == null) {
            throw new GlobalException("流程实例[" + instance.getId() + "]缺少引擎运行时状态");
        }
        return runtime;
    }

    private WfFlowDefinition requirePublished(String flowCode) {
        List<WfFlowDefinition> list = definitionMapper.selectList(
                Wrappers.lambdaQuery(WfFlowDefinition.class)
                        .eq(WfFlowDefinition::getFlowCode, flowCode)
                        .eq(WfFlowDefinition::getPublishStatus, 1)
                        .orderByDesc(WfFlowDefinition::getVersion));
        WfFlowDefinition definition = list.isEmpty() ? null : list.getFirst();
        if (definition == null) {
            throw new GlobalException("流程定义未发布：" + flowCode);
        }
        return definition;
    }

    private FlowDefinition parseDsl(WfFlowDefinition definition) {
        FlowDefinition dsl = JSON.parseObject(definition.getDslJson(), FlowDefinition.class);
        if (dsl == null || dsl.getNodes() == null || dsl.getNodes().isEmpty()) {
            throw new GlobalException("流程定义[" + definition.getFlowCode() + "]的 DSL 为空或损坏");
        }
        // 以库里的编码/名称为准，防止设计器导出 JSON 与目录脱钩
        dsl.setCode(definition.getFlowCode());
        dsl.setName(definition.getFlowName());
        return dsl;
    }

    /** 只有整体推进结束时才把运行态标记为完成，避免并行分支提前置位 */
    private void applyRuntimeStatus(WfEngineRuntime runtime, Resolution resolution) {
        if (resolution.isFinished()) {
            runtime.setStatus(RUNTIME_FINISHED);
        } else if (runtime.getStatus() == null || runtime.getStatus() == RUNTIME_FINISHED) {
            runtime.setStatus(RUNTIME_RUNNING);
        }
    }

    private void persistRuntime(WfEngineRuntime runtime) {
        if (runtime.getId() == null) {
            runtimeMapper.insert(runtime);
        } else {
            runtimeMapper.updateById(runtime);
        }
    }

    /* ---------- 监听器事件 ---------- */

    /** 到达节点：任务节点带上解析出的办理人，其它节点为空 */
    private void fireNodeEnter(WfEngineRuntime runtime, FlowNode node, List<Long> assignees) {
        FlowEventContext context = baseContext(runtime)
                .event(FlowEventType.NODE_ENTER)
                .nodeId(node.getId())
                .nodeType(node.getType())
                .nodeName(node.getName())
                .assignees(assignees == null ? Collections.emptyList() : assignees)
                .build();
        listenerInvoker.fire(FlowEventType.NODE_ENTER, node.getListeners(), DEFAULT_NODE_EVENT, context);
    }

    /** 办理完成并离开节点：通过/驳回时触发，带上动作与审批意见 */
    private void fireNodeLeave(WfEngineRuntime runtime, FlowDefinition dsl, WfTask task, WorkflowTaskActionEnum action) {
        FlowNode node = dsl.node(task.getTaskKey());
        if (node == null) {
            return;
        }
        FlowEventContext context = baseContext(runtime)
                .event(FlowEventType.NODE_LEAVE)
                .nodeId(node.getId())
                .nodeType(node.getType())
                .nodeName(node.getName())
                .action(String.valueOf(action.getCode()))
                .operatorId(task.getAssigneeId())
                .comment(task.getComment())
                .build();
        listenerInvoker.fire(FlowEventType.NODE_LEAVE, node.getListeners(), DEFAULT_NODE_EVENT, context);
    }

    /** 连线被选中：条件节点选边、普通流转、并行分支扩散都走这里 */
    private void fireEdgeTaken(FlowDefinition dsl, WfEngineRuntime runtime, FlowEdge edge) {
        FlowNode fromNode = dsl.node(edge.getFrom());
        FlowEventContext context = baseContext(runtime)
                .event(FlowEventType.EDGE_TAKEN)
                .nodeId(edge.getFrom())
                .nodeType(fromNode == null ? null : fromNode.getType())
                .nodeName(fromNode == null ? null : fromNode.getName())
                .edgeId(edge.getId())
                .fromNodeId(edge.getFrom())
                .toNodeId(edge.getTo())
                .condition(edge.getCondition())
                .build();
        listenerInvoker.fire(FlowEventType.EDGE_TAKEN, edge.getListeners(), DEFAULT_EDGE_EVENT, context);
    }

    /** 事件上下文公共部分：实例元信息 + 变量快照（剔除 __ 开头的引擎内部变量） */
    private FlowEventContext.FlowEventContextBuilder baseContext(WfEngineRuntime runtime) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        variables(runtime).forEach((key, value) -> {
            if (!key.startsWith("__")) {
                snapshot.put(key, value);
            }
        });
        return FlowEventContext.builder()
                .instanceId(runtime.getInstanceId())
                .processKey(asString(snapshot.get("processKey")))
                .processName(asString(snapshot.get("processName")))
                .title(asString(snapshot.get("title")))
                .businessKey(asString(snapshot.get("businessKey")))
                .createBy(asLong(snapshot.get("createBy")))
                .variables(snapshot);
    }

    private FlowEdge edgeBetween(FlowDefinition dsl, String from, String to) {
        return dsl.getEdges().stream()
                .filter(edge -> from.equals(edge.getFrom()) && to.equals(edge.getTo()))
                .findFirst()
                .orElse(null);
    }

    private String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** 循环保护层，防止 DSL 出现环导致死循环。 */
    private static class Guard {
        private int steps = 0;

        void step() {
            if (++steps > 100) {
                throw new GlobalException("流程节点流转超过 100 步，疑似存在环，已中止");
            }
        }
    }
}
