package com.soft.common.workflow.listener;

import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 流程监听器的入参快照。
 *
 * <p>只读语义：监听器可以读取实例与节点信息，但<b>不应该</b>通过它改写流程走向——
 * 引擎的推进结果只由 DSL 与办理动作决定。业务数据请通过业务主键（businessKey）自行查询。</p>
 */
@Data
@Builder
public class FlowEventContext {

    /** 事件类型 */
    private FlowEventType event;

    /** 流程实例 id */
    private Long instanceId;

    /** 流程编码 */
    private String processKey;

    /** 流程名称 */
    private String processName;

    /** 实例标题 */
    private String title;

    /** 业务主键，监听器据此定位业务单据 */
    private String businessKey;

    /** 发起人 id */
    private Long createBy;

    /** 节点 id（事件发生在节点上时非空） */
    private String nodeId;

    /** 节点类型：start/approval/condition/parallel/countersign/end */
    private String nodeType;

    /** 节点名称 */
    private String nodeName;

    /** 连线 id（事件发生在连线上时非空） */
    private String edgeId;

    /** 连线上游节点 id */
    private String fromNodeId;

    /** 连线下游节点 id */
    private String toNodeId;

    /** 连线条件表达式；为空表示无条件流转或默认分支 */
    private String condition;

    /** 办理动作：approve/reject；仅 node_leave 事件有值 */
    private String action;

    /** 操作人 id；仅 node_leave 事件有值 */
    private Long operatorId;

    /** 审批意见；仅 node_leave 事件有值 */
    private String comment;

    /** 到达任务节点时解析出的办理人；其它节点为空列表 */
    private List<Long> assignees = Collections.emptyList();

    /** 引擎运行时变量快照（已剔除 __ 开头的内部变量） */
    private Map<String, Object> variables = Collections.emptyMap();

    /** 读取变量，缺失返回 null */
    public Object variable(String key) {
        return variables == null ? null : variables.get(key);
    }
}
