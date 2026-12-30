package com.soft.sys.quartz.core;

import com.alibaba.fastjson2.JSON;
import com.soft.common.constants.BaseConstant;
import com.soft.common.enums.QuartzIntervalEnum;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysScheduleJob;
import com.soft.sys.quartz.registry.QuartzJobRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.quartz.CronScheduleBuilder;
import org.quartz.Job;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.JobKey;
import org.quartz.Scheduler;
import org.quartz.SchedulerException;
import org.quartz.SimpleScheduleBuilder;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.TriggerKey;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.time.ZoneId;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

/**
 * 统一构建并幂等同步 Quartz 调度器，供启动加载与任务 CRUD 复用。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class QuartzJobConfigurer {

    private final Scheduler scheduler;

    private final QuartzJobRegistry quartzJobRegistry;

    /**
     * 校验并幂等注册/更新一个启用任务
     */
    public void schedule(SysScheduleJob job) {
        validate(job);
        Class<? extends Job> jobClass = quartzJobRegistry.getJobClass(job.getJobClass());

        Date startTime = Optional.ofNullable(job.getStartTime())
                .map(item -> Date.from(item.atZone(ZoneId.systemDefault()).toInstant()))
                .orElse(new Date());
        Date endTime = Optional.ofNullable(job.getEndTime())
                .map(item -> Date.from(item.atZone(ZoneId.systemDefault()).toInstant()))
                .orElse(null);

        JobKey jobKey = JobKey.jobKey(job.getJobClass(), job.getJobGroup());
        TriggerKey triggerKey = TriggerKey.triggerKey(job.getJobClass(), job.getJobGroup());

        JobDetail jobDetail = JobBuilder.newJob(jobClass)
                .withIdentity(jobKey)
                .storeDurably()
                .build();
        fillJobParam(job, jobDetail);

        Trigger trigger = buildTrigger(job, startTime, endTime, jobKey, triggerKey);

        try {
            // 先替换 JobDetail（含 JobDataMap），再按 TriggerKey 判断新建或重调度，保证重复调用幂等
            scheduler.addJob(jobDetail, true);
            if (scheduler.checkExists(triggerKey)) {
                scheduler.rescheduleJob(triggerKey, trigger);
            } else {
                scheduler.scheduleJob(trigger);
            }
            scheduler.start();
        } catch (SchedulerException e) {
            log.error("注册定时任务失败：{}.{}", job.getJobGroup(), job.getJobClass(), e);
            throw new GlobalException("定时任务启动失败");
        }
    }

    /**
     * 幂等移除调度器中的任务
     */
    public void unschedule(String jobClass, String jobGroup) {
        JobKey jobKey = JobKey.jobKey(jobClass, jobGroup);
        try {
            if (scheduler.checkExists(jobKey)) {
                scheduler.deleteJob(jobKey);
            }
        } catch (SchedulerException e) {
            log.error("移除定时任务失败：{}.{}", jobGroup, jobClass, e);
            throw new GlobalException("任务停止失败");
        }
    }

    private Trigger buildTrigger(SysScheduleJob job, Date startTime, Date endTime,
                                 JobKey jobKey, TriggerKey triggerKey) {
        TriggerBuilder<Trigger> builder = TriggerBuilder.newTrigger()
                .withIdentity(triggerKey)
                .forJob(jobKey)
                .startAt(startTime)
                .endAt(endTime);

        if (BaseConstant.QuartzType.QUARTZ_SIMPLE_SCHEDULE.equals(job.getScheduleType())) {
            return builder.withSchedule(buildSimpleSchedule(job)).build();
        }
        return builder.withSchedule(CronScheduleBuilder.cronSchedule(job.getCron())
                .withMisfireHandlingInstructionDoNothing()).build();
    }

    private SimpleScheduleBuilder buildSimpleSchedule(SysScheduleJob job) {
        SimpleScheduleBuilder scheduleBuilder = SimpleScheduleBuilder.simpleSchedule()
                .withMisfireHandlingInstructionNextWithExistingCount();
        int interval = job.getJobInterval();
        return switch (QuartzIntervalEnum.map.get(job.getIntervalType())) {
            case MILLISECONDS -> scheduleBuilder.withIntervalInMilliseconds(interval).repeatForever();
            case SECONDS -> scheduleBuilder.withIntervalInSeconds(interval).repeatForever();
            case MINUTES -> scheduleBuilder.withIntervalInMinutes(interval).repeatForever();
            case HOURS -> scheduleBuilder.withIntervalInHours(interval).repeatForever();
        };
    }

    private void fillJobParam(SysScheduleJob job, JobDetail jobDetail) {
        if (StringUtils.isBlank(job.getJobParam())) {
            return;
        }
        Map<String, Object> paramMap = JSON.parseObject(job.getJobParam());
        if (paramMap == null) {
            return;
        }
        jobDetail.getJobDataMap().putAll(paramMap);
    }

    private void validate(SysScheduleJob job) {
        if (StringUtils.isBlank(job.getJobGroup())) {
            throw new GlobalException("任务组不能为空");
        }
        if (StringUtils.isBlank(job.getJobClass())) {
            throw new GlobalException("作业执行类不能为空");
        }
        if (BaseConstant.QuartzType.QUARTZ_CRON_SCHEDULE.equals(job.getScheduleType())) {
            if (StringUtils.isBlank(job.getCron()) || !CronExpression.isValidExpression(job.getCron())) {
                throw new GlobalException("Cron表达式不合法");
            }
        } else if (BaseConstant.QuartzType.QUARTZ_SIMPLE_SCHEDULE.equals(job.getScheduleType())) {
            if (QuartzIntervalEnum.map.get(job.getIntervalType()) == null) {
                throw new GlobalException("未知的间隔类型");
            }
            if (job.getJobInterval() == null || job.getJobInterval() <= 0) {
                throw new GlobalException("间隔时间必须大于0");
            }
        } else {
            throw new GlobalException("未知的调度类型");
        }
        if (job.getStartTime() != null && job.getEndTime() != null
                && !job.getStartTime().isBefore(job.getEndTime())) {
            throw new GlobalException("结束时间必须晚于开始时间");
        }
        if (StringUtils.isNotBlank(job.getJobParam())) {
            try {
                Map<String, Object> paramMap = JSON.parseObject(job.getJobParam());
                if (paramMap == null) {
                    throw new GlobalException("任务参数必须是JSON对象");
                }
                paramMap.forEach((k, v) -> {
                    if (v != null && !(v instanceof Serializable)) {
                        throw new GlobalException("任务参数必须可序列化");
                    }
                });
            } catch (GlobalException e) {
                throw e;
            } catch (Exception e) {
                throw new GlobalException("任务参数必须是合法的JSON对象");
            }
        }
    }

}
