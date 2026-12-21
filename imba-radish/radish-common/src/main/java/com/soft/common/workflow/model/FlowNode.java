package com.soft.common.workflow.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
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
    public static final String TYPE_OR_SIGN = "orSign";
    public static final String TYPE_END = "end";

    /** 节点唯一标识 */
    private String id;

    /** 节点类型：start/approval/condition/parallel/countersign/orSign/end */
    private String type;

    /** 节点显示名称 */
    private String name;

    /** 画布坐标 */
    private Position pos = new Position();

    /** 节点配置（办理人、会签比例、条件等） */
    private Map<String, Object> config = new HashMap<>();

    /**
     * 节点监听器：到达节点（node_enter）/ 办理完成（node_leave）时执行的 Bean 方法。
     *
     * <p>与 config 分开存放：config 是面向业务的表单参数，listeners 是引擎的扩展点，
     * 混在一起会让设计器渲染和引擎解析互相牵连。</p>
     */
    private List<FlowListenerDef> listeners = new ArrayList<>();

    @Data
    public static class Position {
        private Integer x = 0;
        private Integer y = 0;
    }
}
