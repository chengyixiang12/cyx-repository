package com.soft.sys.quartz.job;

import com.soft.common.constants.QuartzConstant;
import com.soft.sys.quartz.annotation.QuartzJob;
import com.soft.sys.service.SysScheduleJobService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @author cyq
 * @date 2025/11/1
 * @description
 */
@QuartzJob(code = QuartzConstant.JOB_CODE_UPDATE_PRIMARY_KEY, name = "修改主键", description = "更新主键数据")
@DisallowConcurrentExecution
@Slf4j
public class UpdatePrimaryKey implements Job {

    private SysScheduleJobService service;

    @Autowired
    public void setService(SysScheduleJobService service) {
        this.service = service;
    }

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        log.info("修改主键");
    }
}
