package com.soft.workflow.model.request;

import com.soft.sys.model.request.PageDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * @auther cyx
 *  获取待办/已办任务列表请求参数
 * @date 2026/11/19 11:30
 **/
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取待办/已办任务列表请求参数")
public class GetWorkflowTasksDTO extends PageDTO {

    @Schema(description = "关键字检索（流程名称/标题）")
    private String keyword;

    @Schema(description = "办理开始时间（已办任务）")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handleStartTime;

    @Schema(description = "办理结束时间（已办任务）")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime handleEndTime;
}
