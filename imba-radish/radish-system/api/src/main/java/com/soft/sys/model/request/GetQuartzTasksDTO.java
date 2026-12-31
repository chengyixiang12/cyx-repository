package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @author cyq
 * @date 2025/8/17
 * @description
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取定时任务列表请求参数")
public class GetQuartzTasksDTO extends PageDTO {

    @Schema(description = "关键字")
    private String keyword;

    @Schema(description = "状态")
    private String status;
}
