package com.soft.sys.workflow.self.model;

import lombok.Data;

import java.util.HashMap;
import java.util.Map;

/**
 * DSL 节点。类型通过策略模式扩展，新增节点类型只需加一个 FlowNodeHandler，不改引擎主体。
 */
@Data
public class FlowNode {

    public static final String TYPE_START = "start";
    public static final String TYPE_APPROVAL = "approval";
    public static final String TYPE_CONDITION = "condition";
    public static final String TYPE_PARALLEL = "parallel";
    public static final String TYPE_COUNTERSIGN = "countersign";
    public static final String TYPE_END = "end";

    /** 节点唯一标识 */
    private String id;

    /** 节点类型：start/approval/condition/parallel/countersign/end */
    private String type;

    /** 节点显示名称 */
    private String name;

    /** 画布坐标 */
    private Position pos = new Position();

    /** 节点配置（办理人、会签比例、条件等） */
    private Map<String, Object> config = new HashMap<>();

    @Data
    public static class Position {
        private Integer x = 0;
        private Integer y = 0;
    }
}
