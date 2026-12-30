package com.soft.sys.core.handle;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.soft.common.constants.BaseConstant;
import com.soft.sys.entity.SysScheduleJob;
import com.soft.sys.quartz.core.QuartzJobConfigurer;
import com.soft.sys.service.SysScheduleJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @auther cyx
 *  服务启动时，加载数据库中存储的调度任务
 * @date 2025/7/14 13:41
 **/
@Component
@Slf4j
@RequiredArgsConstructor
public class ScheduleJobLoadHandler implements CommandLineRunner {

    private final SysScheduleJobService sysScheduleJobService;

    private final QuartzJobConfigurer quartzJobConfigurer;

    @Override
    public void run(String @NonNull ... args) {
        log.info("加载定时任务");
        LambdaQueryWrapper<SysScheduleJob> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysScheduleJob::getStatus, BaseConstant.Status.STATUS_ENABLE);
        List<SysScheduleJob> sysScheduleJobs = sysScheduleJobService.list(wrapper);

        if (CollectionUtil.isEmpty(sysScheduleJobs)) {
            return;
        }

        for (SysScheduleJob sysScheduleJob : sysScheduleJobs) {
            try {
                quartzJobConfigurer.schedule(sysScheduleJob);
                log.debug("{}-{}定时任务加载", sysScheduleJob.getJobName(), sysScheduleJob.getJobGroup());
            } catch (Exception e) {
                // 单个非法任务不阻塞其余任务和应用启动
                log.error("定时任务加载失败：{}-{}", sysScheduleJob.getJobName(), sysScheduleJob.getJobGroup(), e);
            }
        }
    }
}
