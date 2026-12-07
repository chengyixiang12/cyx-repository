package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.apache.ibatis.type.Alias;

@Data
@Schema(description = "新增流程目录")
@Alias(value = "SaveProcessDTO")
public class SaveProcessDTO {

    @NotBlank(message = "流程编码不能为空")
    @Size(max = 64, message = "流程编码不能超过64个字符")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "流程编码只能包含字母、数字、下划线和短横线")
    @Schema(description = "流程编码（同时作为引擎 flowCode，创建后不可修改）")
    private String processKey;

    @NotBlank(message = "流程名称不能为空")
    @Size(max = 100, message = "流程名称不能超过100个字符")
    @Schema(description = "流程名称")
    private String processName;

    @Size(max = 64)
    @Schema(description = "分类")
    private String category;

    @Size(max = 64)
    @Schema(description = "图标名")
    private String icon;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态：1启用 0停用")
    private Integer status;

    @Size(max = 255)
    @Schema(description = "发起表单/设计器组件路径")
    private String formPath;

    @Pattern(regexp = "^(Y|N)?$", message = "businessKeyRequired 只能是 Y 或 N")
    @Schema(description = "发起时是否必填业务标识：Y/N")
    private String businessKeyRequired;

    @Schema(description = "默认审批人策略：MANUAL / DEPT_LEADER")
    private String assigneeMode;

    @Size(max = 100)
    @Schema(description = "发起权限码")
    private String startPermission;

    @Size(max = 500)
    @Schema(description = "流程说明")
    private String description;

    @Size(max = 500)
    @Schema(description = "备注")
    private String remark;

    @Schema(description = "是否同时创建并发布默认串行流程定义（warm 模式生效）")
    private Boolean createDefaultDefinition;
}
