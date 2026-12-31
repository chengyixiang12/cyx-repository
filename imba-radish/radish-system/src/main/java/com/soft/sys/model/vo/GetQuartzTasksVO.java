package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * @author cyq
 * @date 2025/8/17
 * @description
 */
@Data
@Schema(description = "获取定时任务列表响应参数")
@Alias(value = "GetQuartzTasksVO")
public class GetQuartzTasksVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "任务名称")
    private String jobName;

    @Schema(description = "任务组")
    private String jobGroup;

    @Schema(description = "cron表达式")
    private String cron;

    @Schema(description = "作业执行类标识")
    private String jobClass;

    @Schema(description = "作业执行类名称")
    private String jobClassName;

    @Schema(description = "任务状态；1：启用；0：暂停")
    private Integer status;

    @Schema(description = "调度类型；0：简单调度；1：cron表达式调度")
    private String scheduleType;

    @Schema(description = "执行成功数量")
    private Integer successNum;

    @Schema(description = "执行失败数量")
    private Integer failNum;

    @Schema(description = "执行中数量")
    private Integer executingNum;
}
