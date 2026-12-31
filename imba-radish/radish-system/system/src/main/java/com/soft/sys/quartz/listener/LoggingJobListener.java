package com.soft.sys.quartz.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.soft.common.constants.BaseConstant;
import com.soft.common.constants.QuartzConstant;
import com.soft.sys.entity.SysScheduleJob;
import com.soft.sys.entity.SysScheduleRecord;
import com.soft.sys.quartz.log.QuartzAppender;
import com.soft.sys.service.SysScheduleJobService;
import com.soft.sys.service.SysScheduleRecordService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.JobListener;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * 全局任务执行监听器：记录执行日志与执行状态。
 * 通过 ObjectProvider 延迟获取业务 Service，避免与 SchedulerFactoryBean 形成循环依赖。
 */
@Slf4j
@Component
public class LoggingJobListener implements JobListener {

    private final ObjectProvider<SysScheduleRecordService> recordServiceProvider;

    private final ObjectProvider<SysScheduleJobService> jobServiceProvider;

    public LoggingJobListener(ObjectProvider<SysScheduleRecordService> recordServiceProvider,
                              ObjectProvider<SysScheduleJobService> jobServiceProvider) {
        this.recordServiceProvider = recordServiceProvider;
        this.jobServiceProvider = jobServiceProvider;
    }

    @Override
    public String getName() {
        return QuartzConstant.JOB_LISTENER_NAME;
    }

    @Override
    public void jobToBeExecuted(JobExecutionContext jobExecutionContext) {
        JobDetail jobDetail = jobExecutionContext.getJobDetail();
        String name = jobDetail.getKey().getName();
        String group = jobDetail.getKey().getGroup();

        QuartzAppender.startCollect();
        try {
            LambdaQueryWrapper<SysScheduleJob> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(SysScheduleJob::getJobGroup, group);
            wrapper.eq(SysScheduleJob::getJobClass, name);
            wrapper.select(SysScheduleJob::getId, SysScheduleJob::getJobParam, SysScheduleJob::getJobName);
            SysScheduleJob sysScheduleJob = jobServiceProvider.getObject().getOne(wrapper);
            if (sysScheduleJob == null) {
                log.warn("{}-{}未找到定时器配置，跳过执行记录", group, name);
                QuartzAppender.stopAndGet();
                return;
            }

            Date fireTime = jobExecutionContext.getFireTime();
            LocalDateTime startTime = fireTime.toInstant().atZone(ZoneId.systemDefault()).toLocalDateTime();

            SysScheduleRecord sysScheduleRecord = new SysScheduleRecord();
            sysScheduleRecord.setJobParam(sysScheduleJob.getJobParam());
            sysScheduleRecord.setJobId(sysScheduleJob.getId());
            sysScheduleRecord.setJobName(sysScheduleJob.getJobName());
            sysScheduleRecord.setJobGroup(group);
            sysScheduleRecord.setStartTime(startTime);
            sysScheduleRecord.setStatus(BaseConstant.QuartzRecord.STATUS_EXECUTING);

            recordServiceProvider.getObject().save(sysScheduleRecord);

            MDC.put(QuartzConstant.MDC_JOB_NAME, name);
            MDC.put(QuartzConstant.MDC_JOB_GROUP, group);
            MDC.put(QuartzConstant.MDC_FIRE_TIME, String.valueOf(fireTime.getTime()));
            MDC.put(QuartzConstant.MDC_RECORD_ID, String.valueOf(sysScheduleRecord.getId()));

            log.info("{}-{}任务开始执行", group, name);
        } catch (Exception e) {
            log.error("{}-{}记录任务开始执行失败", group, name, e);
            QuartzAppender.stopAndGet();
            clearMdc();
        }
    }

    @Override
    public void jobExecutionVetoed(JobExecutionContext jobExecutionContext) {
        QuartzAppender.stopAndGet();
        clearMdc();
    }

    @Override
    public void jobWasExecuted(JobExecutionContext jobExecutionContext, JobExecutionException e) {
        try {
            JobDetail jobDetail = jobExecutionContext.getJobDetail();
            String name = jobDetail.getKey().getName();
            String group = jobDetail.getKey().getGroup();

            String collectedLogs = QuartzAppender.stopAndGet();
            if (e != null) {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                collectedLogs = collectedLogs + System.lineSeparator() + sw;
            }

            String recordId = MDC.get(QuartzConstant.MDC_RECORD_ID);
            if (StringUtils.isNotBlank(recordId)) {
                SysScheduleRecord sysScheduleRecord = new SysScheduleRecord();
                sysScheduleRecord.setId(Long.parseLong(recordId));
                sysScheduleRecord.setLogInfo(collectedLogs);
                sysScheduleRecord.setExecutionTime(System.currentTimeMillis() - jobExecutionContext.getFireTime().getTime());
                sysScheduleRecord.setEndTime(LocalDateTime.now());
                sysScheduleRecord.setStatus(e == null
                        ? BaseConstant.QuartzRecord.STATUS_COMPLETED
                        : BaseConstant.QuartzRecord.STATUS_FAIL);
                recordServiceProvider.getObject().updateById(sysScheduleRecord);
            }

            log.info("{}-{}任务执行结束", group, name);
        } finally {
            QuartzAppender.stopAndGet();
            clearMdc();
        }
    }

    private void clearMdc() {
        MDC.remove(QuartzConstant.MDC_JOB_NAME);
        MDC.remove(QuartzConstant.MDC_JOB_GROUP);
        MDC.remove(QuartzConstant.MDC_FIRE_TIME);
        MDC.remove(QuartzConstant.MDC_RECORD_ID);
    }
}
