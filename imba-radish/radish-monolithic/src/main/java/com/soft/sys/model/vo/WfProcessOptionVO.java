package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/** 发起流程下拉选项：只含可发起的流程。 */
@Data
@Schema(description = "可发起流程选项")
public class WfProcessOptionVO {

    @Schema(description = "流程编码")
    private String processKey;

    @Schema(description = "流程名称")
    private String processName;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "图标名")
    private String icon;

    @Schema(description = "流程说明")
    private String description;

    @Schema(description = "发起时是否必填业务标识")
    private String businessKeyRequired;

    @Schema(description = "默认审批人策略")
    private String assigneeMode;

    @Schema(description = "发起表单路径")
    private String formPath;
}
