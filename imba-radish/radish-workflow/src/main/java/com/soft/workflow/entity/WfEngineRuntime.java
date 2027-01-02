package com.soft.workflow.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 自研引擎运行时状态：每个流程实例一条，记录当前游标与变量。
 *
 * <p>自研引擎不单独维护流程实例/任务表，只保留推进必需的最小状态：
 * 当前节点、已走节点顺序（用于驳回定位）、变量与并行汇聚登记。业务侧 wf_instance/wf_task 仍是事实源。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "wf_engine_runtime")
public class WfEngineRuntime extends BaseEntity {

    /** 关联 wf_instance.id */
    @TableField(value = "instance_id")
    private Long instanceId;

    /** 本次实例绑定的定义 id（发起时快照，后续定义改版不影响在途实例） */
    @TableField(value = "definition_id")
    private Long definitionId;

    /** 当前节点 id */
    @TableField(value = "current_node_id")
    private String currentNodeId;

    /** 已走过的节点 id 序列，逗号分隔，用于回退/追溯 */
    @TableField(value = "visited_path")
    private String visitedPath;

    /** 流程变量快照 JSON（业务变量 + 发起人、部门负责人等内置变量） */
    @TableField(value = "variables_json")
    private String variablesJson;

    /** 1=运行中 2=已完成 */
    @TableField(value = "status")
    private Integer status;
}
