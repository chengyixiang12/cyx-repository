package com.soft.workflow.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 自研引擎的流程定义表。
 *
 * <p>一个 flow_code 多条版本记录；publish_status：0=草稿/未发布，1=已发布，9=失效。
 * DSL 全量存在 dsl_json 一列，不拆 node/edge 子表——设计器产出即一个 JSON，
 * 读写都是整份替换，拆表只会增加一致性负担。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName(value = "wf_flow_definition")
public class WfFlowDefinition extends BaseEntity {

    @TableField(value = "flow_code")
    private String flowCode;

    @TableField(value = "flow_name")
    private String flowName;

    @TableField(value = "version")
    private Integer version;

    /** 完整 DSL JSON（FlowDefinition 序列化） */
    @TableField(value = "dsl_json")
    private String dslJson;

    /** 0=未发布 1=已发布 9=已失效 */
    @TableField(value = "publish_status")
    private Integer publishStatus;

    /** 1=启用 0=停用 */
    @TableField(value = "activity_status")
    private Integer activityStatus;

    @TableField(value = "category")
    private String category;

    @TableField(value = "form_path")
    private String formPath;
}
