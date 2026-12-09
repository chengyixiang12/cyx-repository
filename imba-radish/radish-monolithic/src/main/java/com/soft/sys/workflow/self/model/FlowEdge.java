package com.soft.sys.workflow.self.model;

import lombok.Data;

/**
 * DSL 连线。condition 为空表示默认流转；非空时为表达式，条件节点据此选择出边。
 */
@Data
public class FlowEdge {

    /** 连线唯一标识 */
    private String id;

    /** 起点节点 id */
    private String from;

    /** 终点节点 id */
    private String to;

    /** 流转条件表达式，如 amount > 5000；为空表示无条件 */
    private String condition;

    /** 条件节点默认出边标记：所有条件都不匹配时走该边 */
    private Boolean defaultBranch = false;
}
