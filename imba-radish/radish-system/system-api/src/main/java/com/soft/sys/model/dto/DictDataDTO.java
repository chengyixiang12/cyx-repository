package com.soft.sys.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @author cyq
 * @date 2025/10/29
 * @description
 */
@Data
@Schema(description = "字典数据")
public class DictDataDTO {

    @Schema(description = "值")
    private String value;

    @Schema(description = "标签")
    private String label;
}
