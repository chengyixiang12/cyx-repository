package com.soft.sys.quartz.job;

import com.soft.common.constants.QuartzConstant;
import com.soft.sys.quartz.annotation.QuartzJob;
import com.soft.sys.service.SysFileService;
import lombok.extern.slf4j.Slf4j;
import org.quartz.DisallowConcurrentExecution;
import org.quartz.Job;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * @auther cyx
 *
 * @date 2025/7/14 14:22
 **/
@QuartzJob(code = QuartzConstant.JOB_CODE_NMAP_SCAN, name = "Nmap扫描", description = "扫描存储资源")
@DisallowConcurrentExecution
@Slf4j
public class NmapScanScheduler implements Job {

    private SysFileService sysFileService;

    @Autowired
    public void setSysFileService(SysFileService sysFileService) {
        this.sysFileService = sysFileService;
    }

    @Override
    public void execute(JobExecutionContext jobExecutionContext) throws JobExecutionException {
        log.info("扫描。。。");
    }
}
