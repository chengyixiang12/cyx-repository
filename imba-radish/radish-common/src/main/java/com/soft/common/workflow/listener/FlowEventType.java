package com.soft.common.workflow.listener;

import lombok.Getter;

/**
 * 流程事件类型。
 *
 * <p>只在引擎推进的关键时刻抛出，不覆盖审批留痕等框架表操作——
 * 那些已有 {@code WorkflowEventPublisher} 的 Spring Event 负责。</p>
 */
@Getter
public enum FlowEventType {

    /** 到达某个节点：开始/条件/网关/审批/结束节点进入时都会触发 */
    NODE_ENTER("node_enter", "到达节点"),

    /** 节点办理完成：审批通过或驳回后、流转下游之前触发 */
    NODE_LEAVE("node_leave", "节点办理完成"),

    /** 连线被选中：条件表达式命中（或走默认分支）后触发 */
    EDGE_TAKEN("edge_taken", "连线被选中");

    private final String code;

    private final String label;

    FlowEventType(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public static FlowEventType of(String code) {
        for (FlowEventType type : values()) {
            if (type.code.equalsIgnoreCase(code)) {
                return type;
            }
        }
        return null;
    }
}
