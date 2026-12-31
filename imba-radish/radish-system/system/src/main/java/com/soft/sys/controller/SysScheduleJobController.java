package com.soft.sys.controller;

import com.soft.common.constants.BaseConstant;
import com.soft.sys.entity.SysScheduleJob;
import com.soft.sys.model.request.CreateJobDTO;
import com.soft.sys.model.request.EditJobDTO;
import com.soft.sys.model.request.GetQuartzTasksDTO;
import com.soft.sys.model.vo.GetJobVO;
import com.soft.sys.model.vo.GetQuartzTasksVO;
import com.soft.sys.model.vo.JobClassVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.common.resultapi.R;
import com.soft.sys.quartz.registry.QuartzJobRegistry;
import com.soft.sys.service.SysScheduleJobService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * @auther cyx
 *
 * @date 2025/7/14 13:44
 **/
@RestController
@Slf4j
@RequestMapping(value = "/scheduleJob")
@Tag(name = "定时任务")
@Validated
public class SysScheduleJobController {

    private final SysScheduleJobService sysScheduleJobService;

    private final Scheduler scheduler;

    private final QuartzJobRegistry quartzJobRegistry;

    public SysScheduleJobController(SysScheduleJobService sysScheduleJobService, Scheduler scheduler,
                                    QuartzJobRegistry quartzJobRegistry) {
        this.sysScheduleJobService = sysScheduleJobService;
        this.scheduler = scheduler;
        this.quartzJobRegistry = quartzJobRegistry;
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @GetMapping(value = "/jobClasses")
    @Operation(summary = "获取定时任务执行类下拉选项")
    public R<List<JobClassVO>> getJobClasses() {
        return R.ok(quartzJobRegistry.listOptions());
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_add')")
    @PostMapping(value = "/createJob")
    @Operation(summary = "创建定时任务")
    public R<Object> createJob(@RequestBody @Valid CreateJobDTO request) {
        // 同任务组下的作业执行类是否重复由唯一索引兜底，冲突时全局异常处理器返回具体提示
        sysScheduleJobService.createJob(request);
        return R.ok("创建成功");
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @PostMapping(value = "/getQuartzTasks")
    @Operation(summary = "获取定时任务列表")
    public R<PageVO<GetQuartzTasksVO>> getQuartzTasks(@RequestBody @Valid GetQuartzTasksDTO request) {
        PageVO<GetQuartzTasksVO> pageVo = sysScheduleJobService.getQuartzTasks(request);
        return R.ok(pageVo);
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_edit')")
    @GetMapping(value = "/startJob")
    @Operation(summary = "启用任务")
    public R<Object> startJob(@RequestParam(value = "id", required = false) @NotNull(message = "主键不能为空") Long id) {
        sysScheduleJobService.startJob(id);
        return R.ok("任务已启动");
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_edit')")
    @GetMapping(value = "/stopJob")
    @Operation(summary = "停止任务")
    public R<Object> stopJob(@RequestParam(value = "id", required = false) @NotNull(message = "主键不能为空") Long id) {
        sysScheduleJobService.stopJob(id);
        return R.ok("任务已停止");
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @GetMapping(value = "/parseCron")
    @Operation(summary = "解析cron表达式")
    @Parameter(name = "cronExpress", description = "cron表达式", required = true, in = ParameterIn.QUERY)
    public R<List<String>> parseCron(@RequestParam(value = "cronExpress", required = false) @NotBlank String cronExpress) {
        List<String> resultList = new ArrayList<>();

        CronExpression expression = CronExpression.parse(cronExpress);
        LocalDateTime now = LocalDateTime.now();
        List<LocalDateTime> nextTimes = new ArrayList<>();

        LocalDateTime next = expression.next(now);
        for (int i = 0; i < 5 && next != null; i++) {
            nextTimes.add(next);
            next = expression.next(next); // 获取下一个时间
        }

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        for (LocalDateTime time : nextTimes) {
            resultList.add(time.format(formatter));
        }
        return R.ok(resultList);
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @GetMapping(value = "/getJob")
    @Operation(summary = "获取job详情")
    public R<GetJobVO> getJob(@RequestParam(value = "id", required = false) @NotNull(message = "id不能为空") Long id) {
        GetJobVO getJobVo = sysScheduleJobService.getJob(id);
        return R.ok(getJobVo);
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_edit')")
    @PutMapping(value = "/editJob")
    @Operation(summary = "修改job")
    public R<Object> editJob(@RequestBody @Valid EditJobDTO request) {
        sysScheduleJobService.editJob(request);
        return R.ok("修改成功");
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_del')")
    @DeleteMapping(value = "/deleteJob")
    @Operation(summary = "删除job")
    public R<Object> deleteJob(@RequestParam(value = "id", required = false) @NotNull(message = "id不能为空") Long id) {
        sysScheduleJobService.deleteJob(id);
        return R.ok("删除成功");
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_exec')")
    @GetMapping(value = "/execImmediately")
    @Operation(summary = "立即执行")
    public R<Object> execImmediately(@RequestParam(value = "id", required = false) @NotNull(message = "id不能为空") Long id) {
        SysScheduleJob sysScheduleJob = sysScheduleJobService.getById(id);
        if (BaseConstant.Status.STATUS_BAN.equals(sysScheduleJob.getStatus())) {
            return R.fail("任务还未启动");
        }

        String jobClass = sysScheduleJob.getJobClass();
        String jobGroup = sysScheduleJob.getJobGroup();

        try {
            JobKey jobKey = new JobKey(jobClass, jobGroup);

            // 检查任务是否存在
            if (scheduler.checkExists(jobKey)) {
                // 立即触发任务执行
                scheduler.triggerJob(jobKey);
                return R.ok("任务执行成功");
            } else {
                log.warn("任务不存在: {}.{}", jobGroup, jobClass);
                return R.fail("任务还未启动");
            }
        } catch (SchedulerException e) {
            log.error("立即执行任务失败: {}.{}", jobGroup, jobClass, e);
            return R.fail("立即执行任务失败");
        }
    }
}
