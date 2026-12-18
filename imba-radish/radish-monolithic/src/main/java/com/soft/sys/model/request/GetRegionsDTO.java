package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;

/**
 * 分页查询行政区划
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "获取行政区划列表请求参数")
@Alias(value = "GetRegionsDTO")
public class GetRegionsDTO extends PageDTO {

    @Schema(description = "关键字（编码 / 名称）")
    private String keyword;

    @Schema(description = "层级：1~5")
    private Integer level;

    @Schema(description = "状态：1 启用 0 停用")
    private Integer status;
}
