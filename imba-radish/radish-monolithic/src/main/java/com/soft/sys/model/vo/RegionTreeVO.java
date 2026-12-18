package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 行政区划树节点
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@Schema(description = "行政区划树节点")
@Alias(value = "RegionTreeVO")
public class RegionTreeVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "父级主键")
    private String parentId;

    @Schema(description = "行政区划代码")
    private String code;

    @Schema(description = "区划名称")
    private String name;

    @Schema(description = "简称 / 别名")
    private String shortName;

    @Schema(description = "层级：1~5")
    private Integer level;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;

    @Schema(description = "是否存在下级（懒加载表格 / 懒加载树选择器用）")
    private Boolean hasChildren;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;

    @Schema(description = "子节点（仅树查询时填充）")
    private List<RegionTreeVO> children = new ArrayList<>();
}
