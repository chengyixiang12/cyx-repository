package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 *
 * @author cyx
 * @date 2026-11-29
 */
@Data
@Schema(description = "获取定时任务参数")
public class GetParamsVO {

    @Schema(description = "参数")
    private String param;
}
