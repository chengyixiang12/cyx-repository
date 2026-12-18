package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.math.BigDecimal;

/**
 * 新增行政区划
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@Schema(description = "新增行政区划")
@Alias(value = "SaveRegionDTO")
public class SaveRegionDTO {

    @Schema(description = "区划名称")
    @NotBlank(message = "区划名称不能为空")
    @Size(max = 64, message = "区划名称不能超过 64 个字符")
    private String name;

    @Schema(description = "行政区划代码（6 位省/市/县，9 位乡镇街道，12 位村社区）")
    @NotBlank(message = "区划编码不能为空")
    @Pattern(regexp = "^\\d{6}(\\d{3}){0,2}$", message = "区划编码须为 6、9 或 12 位数字")
    private String code;

    @Schema(description = "简称 / 别名")
    @Size(max = 32, message = "简称不能超过 32 个字符")
    private String shortName;

    @Schema(description = "父级区划主键，为空表示顶级区划")
    private Long parentId;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    @Schema(description = "备注")
    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
