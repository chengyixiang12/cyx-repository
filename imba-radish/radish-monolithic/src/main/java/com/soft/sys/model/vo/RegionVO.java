package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 行政区划详情 / 列表项
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@Schema(description = "行政区划")
@Alias(value = "RegionVO")
public class RegionVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "父级主键")
    private String parentId;

    @Schema(description = "父级编码")
    private String parentCode;

    @Schema(description = "父级名称")
    private String parentName;

    @Schema(description = "行政区划代码")
    private String code;

    @Schema(description = "区划名称")
    private String name;

    @Schema(description = "简称 / 别名")
    private String shortName;

    @Schema(description = "层级：1~5")
    private Integer level;

    @Schema(description = "经度")
    private BigDecimal longitude;

    @Schema(description = "纬度")
    private BigDecimal latitude;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
