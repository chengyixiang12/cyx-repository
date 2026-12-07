package com.soft.sys.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 流程目录（业务侧事实源）。
 *
 * <p>与 warm-flow 的 {@code flow_definition} 只通过 {@code process_key = flow_code} 关联。
 * 引擎表的版本、发布状态、节点由引擎自己维护，本表不存 definition_id（会随版本变化），
 * 也不复制发布状态（避免双写不一致），页面展示时只读投影。</p>
 */
@EqualsAndHashCode(callSuper = true)
@Data
@TableName("wf_process")
public class WfProcess extends BaseEntity {

    /** 流程编码：= flow_definition.flow_code = wf_instance.process_key */
    @TableField("process_key")
    private String processKey;

    @TableField("process_name")
    private String processName;

    /** 以下可空字段显式允许更新为 null，否则 MP 默认策略会跳过，前端「清空」不生效 */
    @TableField(value = "category", updateStrategy = FieldStrategy.ALWAYS)
    private String category;

    @TableField(value = "icon", updateStrategy = FieldStrategy.ALWAYS)
    private String icon;

    @TableField("sort_order")
    private Integer sortOrder;

    /** 1 启用 / 0 停用 */
    @TableField("status")
    private Integer status;

    @TableField(value = "form_path", updateStrategy = FieldStrategy.ALWAYS)
    private String formPath;

    /** Y / N */
    @TableField(value = "business_key_required", updateStrategy = FieldStrategy.ALWAYS)
    private String businessKeyRequired;

    /** MANUAL / DEPT_LEADER */
    @TableField(value = "assignee_mode", updateStrategy = FieldStrategy.ALWAYS)
    private String assigneeMode;

    @TableField(value = "start_permission", updateStrategy = FieldStrategy.ALWAYS)
    private String startPermission;

    @TableField(value = "description", updateStrategy = FieldStrategy.ALWAYS)
    private String description;

    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
