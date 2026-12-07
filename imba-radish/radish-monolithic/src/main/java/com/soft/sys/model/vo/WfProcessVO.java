package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 流程目录行；引擎相关字段为只读投影，不落库。 */
@Data
@Schema(description = "流程目录")
public class WfProcessVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "流程编码（= flowCode）")
    private String processKey;

    @Schema(description = "流程名称")
    private String processName;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "图标名")
    private String icon;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "业务状态：1启用 0停用")
    private Integer status;

    @Schema(description = "发起表单路径")
    private String formPath;

    @Schema(description = "发起时是否必填业务标识")
    private String businessKeyRequired;

    @Schema(description = "默认审批人策略")
    private String assigneeMode;

    @Schema(description = "发起权限码")
    private String startPermission;

    @Schema(description = "流程说明")
    private String description;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "创建时间")
    private String createTime;

    @Schema(description = "是否已接入外部引擎")
    private Boolean engineAvailable;

    @Schema(description = "引擎当前生效定义id")
    private String engineDefinitionId;

    @Schema(description = "引擎定义版本")
    private String engineVersion;

    @Schema(description = "引擎发布状态：0未发布 1已发布 9失效")
    private Integer enginePublishStatus;

    @Schema(description = "引擎激活状态：0挂起 1激活")
    private Integer engineActivityStatus;

    @Schema(description = "引擎定义节点数")
    private Integer engineNodeCount;

    @Schema(description = "运行中实例数")
    private Long runningInstanceCount;

    @Schema(description = "是否可发起：业务启用 且（未接引擎 或 引擎已发布）")
    private Boolean startable;
}
