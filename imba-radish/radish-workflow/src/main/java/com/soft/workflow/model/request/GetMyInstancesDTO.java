package com.soft.workflow.model.request;

import com.soft.sys.model.request.PageDTO;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * @auther cyx
 *  获取我发起的流程列表请求参数
 * @date 2026/11/19 11:30
 **/
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取我发起的流程列表请求参数")
public class GetMyInstancesDTO extends PageDTO {

    @Schema(description = "关键字检索（流程名称/标题）")
    private String keyword;

    @Schema(description = "实例状态；1：运行中；2：已完成；3：已终止")
    private Integer status;

    @Schema(description = "发起开始时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createStartTime;

    @Schema(description = "发起结束时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createEndTime;
}
