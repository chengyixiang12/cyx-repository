package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 *
 * @author cyx
 * @date 2026-11-29
 */
@Data
@Schema(description = "获取定时任务详情")
public class GetLogDetailVO {

    @Schema(description = "定时任务详情")
    private String logDetail;
}
