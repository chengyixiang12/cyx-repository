package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * 系统配置项（含元数据与当前值）
 */
@Schema(description = "系统配置项")
@Data
@Alias(value = "SystemConfigItemVO")
public class SystemConfigItemVO {

    @Schema(description = "配置记录 ID（字符串返回，避免前端 JS 长整型精度丢失）")
    private String id;

    @Schema(description = "状态：1 启用，0 停用")
    private Integer status;

    @Schema(description = "配置键")
    private String key;

    @Schema(description = "配置项显示名")
    private String label;

    @Schema(description = "分组编码")
    private String group;

    @Schema(description = "分组显示名")
    private String groupName;

    @Schema(description = "值类型：string/number/boolean")
    private String type;

    @Schema(description = "当前配置值")
    private String value;

    @Schema(description = "默认值")
    private String defaultValue;

    @Schema(description = "是否必填")
    private Boolean required;

    @Schema(description = "最大字符数")
    private Integer maxLength;

    @Schema(description = "配置项说明")
    private String description;

    @Schema(description = "输入框占位提示")
    private String placeholder;

    @Schema(description = "是否允许未登录页面读取")
    private Boolean publicVisible;

    @Schema(description = "排序号")
    private Integer sort;
}
