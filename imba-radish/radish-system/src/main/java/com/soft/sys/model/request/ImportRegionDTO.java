package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.math.BigDecimal;

/**
 * 行政区划导入项（批量 JSON 导入，也兼容省市区嵌套树的展开结果）
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@Schema(description = "行政区划导入项")
@Alias(value = "ImportRegionDTO")
public class ImportRegionDTO {

    @Schema(description = "行政区划代码（6 位省/市/县，9 位乡镇街道，12 位村社区）", example = "110101")
    private String code;

    @Schema(description = "区划名称", example = "东城区")
    private String name;

    @Schema(description = "简称 / 别名")
    private String shortName;

    @Schema(description = "父级区划代码；不传时按编码规则自动推断")
    private String parentCode;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态：1 启用 0 停用，默认 1")
    private Integer status;

    @Schema(description = "备注")
    private String remark;
}
