package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 定时任务执行类下拉选项
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "定时任务执行类下拉选项")
public class JobClassVO {

    @Schema(description = "执行类标识")
    private String code;

    @Schema(description = "展示名称")
    private String name;

    @Schema(description = "功能说明")
    private String description;
}
