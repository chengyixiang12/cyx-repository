package com.soft.sys.workflow.self.model;

import lombok.Data;

/**
 * DSL 中的监听器配置项，挂在 {@link FlowNode#getListeners()} 或 {@link FlowEdge#getListeners()} 上。
 *
 * <pre>{@code
 * { "event": "node_enter", "bean": "orderPaidListener", "method": "onEvent", "ignoreError": true }
 * }</pre>
 *
 * <p>event 留空时按挂载位置取默认值：节点默认 node_enter，连线默认 edge_taken。</p>
 */
@Data
public class FlowListenerDef {

    /** 事件类型：node_enter / node_leave / edge_taken；留空取挂载位置的默认事件 */
    private String event;

    /** Spring Bean 名 */
    private String bean;

    /** 方法名；留空时若 Bean 实现了 FlowListener 则调 onEvent */
    private String method;

    /** 监听器抛异常时是否跳过：true=记日志继续（默认），false=向上抛出并由事务回滚 */
    private Boolean ignoreError = Boolean.TRUE;

    /** 备注，仅设计器展示 */
    private String remark;
}
