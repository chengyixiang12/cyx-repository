package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;

/**
 * 编辑行政区划
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "编辑行政区划")
@Alias(value = "EditRegionDTO")
public class EditRegionDTO extends SaveRegionDTO {

    @Schema(description = "主键")
    @NotNull(message = "id不能为空")
    private Long id;
}
