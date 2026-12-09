package com.soft.sys.workflow.self.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 自研流程定义 DSL 根对象，即设计器的产出物。
 *
 * <p>一个 flowCode 可对应多个版本，version 递增；同一时刻只有一个版本处于已发布状态。
 * 节点通过 {@link FlowNode#getId()} 唯一标识，{@link FlowEdge} 描述节点间的有向流转。</p>
 */
@Data
public class FlowDefinition {

    /** 流程编码，与 wf_process.process_key 对齐 */
    private String code;

    /** 流程名称 */
    private String name;

    /** 版本号，从 1 开始，每次 copy/publish 递增 */
    private Integer version = 1;

    /** 分类（设计器分类下拉） */
    private String category;

    /** 业务表单路径（指向前端路由组件） */
    private String formPath;

    /** 节点列表 */
    private List<FlowNode> nodes = new ArrayList<>();

    /** 连线列表 */
    private List<FlowEdge> edges = new ArrayList<>();

    /**
     * 取开始节点；自研引擎约定每个定义有且仅有一个 start 节点。
     */
    public FlowNode startNode() {
        return nodes.stream().filter(n -> FlowNode.TYPE_START.equals(n.getType())).findFirst().orElse(null);
    }

    public FlowNode node(String nodeId) {
        if (nodeId == null) {
            return null;
        }
        return nodes.stream().filter(n -> nodeId.equals(n.getId())).findFirst().orElse(null);
    }
}
