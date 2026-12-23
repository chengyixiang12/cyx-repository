package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * 新增或编辑系统配置项（含元数据）
 */
@Schema(description = "新增或编辑系统配置项")
@Data
@Alias(value = "SaveSystemConfigItemDTO")
public class SaveSystemConfigItemDTO {

    @Schema(description = "记录 ID，编辑时必传，新增时不传")
    private Long id;

    @Schema(description = "配置键，例如 app.copyright；编辑时不可修改")
    @NotBlank(message = "配置键不能为空")
    private String configKey;

    @Schema(description = "配置项显示名")
    @NotBlank(message = "显示名不能为空")
    private String configLabel;

    @Schema(description = "分组编码")
    @NotBlank(message = "分组编码不能为空")
    private String configGroup;

    @Schema(description = "分组显示名")
    @NotBlank(message = "分组显示名不能为空")
    private String configGroupName;

    @Schema(description = "值/控件类型：string/number/boolean")
    @NotBlank(message = "值类型不能为空")
    private String valueType;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "配置值（新增时的初始值；编辑时不修改值）")
    private String configValue;

    @Schema(description = "排序号，越小越靠前")
    private Integer sortOrder;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "最大字符数，0 表示不限制")
    private Integer maxLength;

    @Schema(description = "是否允许匿名读取（还需代码白名单放行）")
    private Boolean publicVisible;

    @Schema(description = "配置项说明")
    private String description;

    @Schema(description = "输入框占位提示")
    private String placeholder;

    @Schema(description = "状态：1 启用，0 停用")
    private Integer status;
}
