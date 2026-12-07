package com.soft.sys.workflow.warm;

import com.alibaba.fastjson2.JSON;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.WfInstance;
import com.soft.sys.entity.WfTask;
import com.soft.sys.enums.WorkflowTaskActionEnum;
import com.soft.sys.workflow.WorkflowEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.warm.flow.core.dto.FlowParams;
import org.dromara.warm.flow.core.entity.Instance;
import org.dromara.warm.flow.core.entity.Task;
import org.dromara.warm.flow.core.entity.User;
import org.dromara.warm.flow.core.enums.FlowStatus;
import org.dromara.warm.flow.core.enums.SkipType;
import org.dromara.warm.flow.core.service.DefService;
import org.dromara.warm.flow.core.service.InsService;
import org.dromara.warm.flow.core.service.TaskService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * warm-flow 1.8.9 适配器。
 *
 * <p>职责划分：warm-flow 持有流程定义、节点流转、网关与引擎侧 flow_* 任务；
 * {@code WorkflowServiceImpl} 仍持有 wf_instance / wf_task（待办、留痕、通知）。
 * 两者通过 V9 新增的 wf_instance.engine_instance_id 与 wf_task.engine_task_id 对齐，
 * 不复制引擎任务表，也不做双写。</p>
 *
 * <p>办理人解析优先取引擎任务的 {@code user:<id>} 权限标识；当前默认流程定义未绑定
 * 具体人员，因此回退到门面层发起时给定的审批人序列（按节点序号推进）。
 * 需要「部门经理审批 / 按角色会签」时，在流程定义的 permissionFlag 中写入对应标识，
 * 或由 {@link OrgResolver} 扩展办理人表达式。</p>
 *
 * <p>由 {@code radish.workflow.engine=warm} 启用，与 NoopWorkflowEngine 互斥注册；
 * 未启用时本类不进容器，可零成本回退。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "radish.workflow", name = "engine", havingValue = "warm")
public class WarmFlowWorkflowEngine implements WorkflowEngine {

    public static final String ENGINE_NAME = "warm";

    private static final String USER_PREFIX = WarmFlowPermissionHandler.USER_PREFIX;

    private final DefService defService;

    private final InsService insService;

    private final TaskService taskService;

    private final OrgResolver orgResolver;

    @Override
    public String getName() {
        return ENGINE_NAME;
    }

    @Override
    public List<NextTask> resolveFirstTasks(WfInstance instance, List<Long> assigneeIds) {
        String flowCode = instance.getProcessKey();
        if (defService.getPublishByFlowCode(flowCode) == null) {
            // processKey 来自流程目录 wf_process，warm 模式下必须存在同编码的已发布定义
            throw new GlobalException("流程定义未发布：" + flowCode
                    + "（请在「流程定义」页面发布该流程，或重启触发默认定义补齐）");
        }

        Map<String, Object> variables = new HashMap<>();
        variables.put("businessKey", instance.getBusinessKey());
        variables.put("assignees", assigneeIds == null ? List.of() : assigneeIds);
        Long deptLeader = orgResolver.deptLeaderOf(instance.getCreateBy());
        if (deptLeader != null) {
            variables.put("deptLeader", deptLeader);
        }

        FlowParams params = FlowParams.build()
                .flowCode(flowCode)
                .variable(variables);
        // businessId 限制 40 字符，用自研实例主键（数字）而非业务单号，避免超长
        Instance flowInstance = insService.start(String.valueOf(instance.getId()), params);
        // start() 之后门面层一定会 updateById(instance)，此处赋值会被自动持久化
        instance.setEngineInstanceId(flowInstance.getId());
        return toNextTasks(flowInstance.getId(), assigneeIds, 0);
    }

    @Override
    public List<NextTask> resolveNextTasks(WfInstance instance, WfTask handledTask, WorkflowTaskActionEnum action) {
        if (action != WorkflowTaskActionEnum.APPROVE) {
            // 驳回由门面层直接落终止状态，转办只在任务维度换人，均不推进引擎节点
            return Collections.emptyList();
        }
        if (handledTask.getEngineTaskId() == null || instance.getEngineInstanceId() == null) {
            throw new GlobalException("任务缺少引擎映射，无法办理（请确认已执行 V9 迁移并导入流程定义）");
        }

        FlowParams params = FlowParams.build()
                .skipType(SkipType.PASS.getKey())
                .message(handledTask.getComment());
        Instance current = taskService.skip(handledTask.getEngineTaskId(), params);
        if (current == null || FlowStatus.isFinished(current.getFlowStatus())) {
            return Collections.emptyList();
        }
        int offset = handledTask.getNodeOrder() == null ? 0 : handledTask.getNodeOrder();
        return toNextTasks(instance.getEngineInstanceId(), parseAssigneeIds(instance), offset);
    }

    /**
     * 把引擎当前待办投影成门面层的 NextTask 列表
     *
     * @param fallbackAssignees 发起时指定的审批人序列（引擎未绑定具体人时使用）
     * @param offset            已消耗的节点数，保证串行序列按顺序推进
     */
    private List<NextTask> toNextTasks(Long flowInstanceId, List<Long> fallbackAssignees, int offset) {
        List<Task> tasks = taskService.getByInsId(flowInstanceId);
        if (tasks == null || tasks.isEmpty()) {
            return Collections.emptyList();
        }
        List<NextTask> result = new ArrayList<>(tasks.size());
        for (int i = 0; i < tasks.size(); i++) {
            Task task = tasks.get(i);
            Long assignee = resolveAssignee(task);
            if (assignee == null && fallbackAssignees != null) {
                int index = offset + i;
                if (index < fallbackAssignees.size()) {
                    assignee = fallbackAssignees.get(index);
                }
            }
            if (assignee == null) {
                throw new GlobalException("节点「" + task.getNodeName() + "」未解析到办理人，请检查流程定义 permissionFlag");
            }
            NextTask next = new NextTask();
            next.setNodeOrder(offset + i + 1);
            next.setTaskKey(task.getNodeCode());
            next.setTaskName(task.getNodeName());
            next.setEngineTaskId(task.getId());
            next.setAssigneeId(assignee);
            result.add(next);
        }
        return result;
    }

    /**
     * 优先从引擎任务的权限标识中解析 {@code user:<id>}；未绑定具体人时返回 null 由门面回退。
     */
    private Long resolveAssignee(Task task) {
        List<String> flags = task.getPermissionList();
        if (flags != null) {
            for (String flag : flags) {
                Long id = parseUserId(flag);
                if (id != null) {
                    return id;
                }
            }
        }
        List<User> users = task.getUserList();
        if (users != null) {
            for (User user : users) {
                Long id = parseUserId(user.getProcessedBy());
                if (id != null) {
                    return id;
                }
            }
        }
        return null;
    }

    private Long parseUserId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String raw = value.startsWith(USER_PREFIX) ? value.substring(USER_PREFIX.length()) : value;
        try {
            return Long.valueOf(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<Long> parseAssigneeIds(WfInstance instance) {
        try {
            List<Long> ids = JSON.parseArray(instance.getEngineData(), Long.class);
            return ids == null ? Collections.emptyList() : ids;
        } catch (Exception e) {
            log.warn("解析审批人序列失败，实例 {}", instance.getId(), e);
            return Collections.emptyList();
        }
    }
}
