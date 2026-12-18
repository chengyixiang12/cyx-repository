package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.util.ArrayList;
import java.util.List;

/**
 * 行政区划导入结果
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@Schema(description = "行政区划导入结果")
@Alias(value = "RegionImportResultVO")
public class RegionImportResultVO {

    @Schema(description = "本次提交条数")
    private Integer total = 0;

    @Schema(description = "新增条数")
    private Integer inserted = 0;

    @Schema(description = "更新条数")
    private Integer updated = 0;

    @Schema(description = "失败条数")
    private Integer failed = 0;

    @Schema(description = "失败明细（最多返回前 100 条）")
    private List<String> errors = new ArrayList<>();
}
