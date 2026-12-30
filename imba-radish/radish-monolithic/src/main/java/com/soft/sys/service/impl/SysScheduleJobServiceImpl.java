package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.BaseConstant;
import com.soft.common.constants.DictConstant;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysScheduleJob;
import com.soft.sys.entity.SysScheduleRecord;
import com.soft.sys.mapper.SysScheduleJobMapper;
import com.soft.sys.mapper.SysScheduleRecordMapper;
import com.soft.sys.model.dto.DictDataDTO;
import com.soft.sys.model.request.CreateJobDTO;
import com.soft.sys.model.request.EditJobDTO;
import com.soft.sys.model.request.GetQuartzTasksDTO;
import com.soft.sys.model.vo.GetJobVO;
import com.soft.sys.model.vo.GetQuartzTasksVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.quartz.core.QuartzJobConfigurer;
import com.soft.sys.quartz.registry.QuartzJobRegistry;
import com.soft.sys.service.SysDictDataService;
import com.soft.sys.service.SysScheduleJobService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author cyq
 * @description 针对表【sys_schedule_job(调度任务表)】的数据库操作Service实现
 * @createDate 2025-07-11 19:56:32
 */
@Service
public class SysScheduleJobServiceImpl extends ServiceImpl<SysScheduleJobMapper, SysScheduleJob>
        implements SysScheduleJobService {

    private final SysScheduleJobMapper sysScheduleJobMapper;

    private final SysScheduleRecordMapper sysScheduleRecordMapper;

    private final SysDictDataService sysDictDataService;

    private final QuartzJobConfigurer quartzJobConfigurer;

    private final QuartzJobRegistry quartzJobRegistry;

    public SysScheduleJobServiceImpl(SysScheduleJobMapper sysScheduleJobMapper,
                                     SysScheduleRecordMapper sysScheduleRecordMapper,
                                     SysDictDataService sysDictDataService,
                                     QuartzJobConfigurer quartzJobConfigurer,
                                     QuartzJobRegistry quartzJobRegistry) {
        this.sysScheduleJobMapper = sysScheduleJobMapper;
        this.sysScheduleRecordMapper = sysScheduleRecordMapper;
        this.sysDictDataService = sysDictDataService;
        this.quartzJobConfigurer = quartzJobConfigurer;
        this.quartzJobRegistry = quartzJobRegistry;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void createJob(CreateJobDTO request) {
        checkJobKeyNotExists(request.getJobGroup(), request.getJobClass());

        SysScheduleJob job = new SysScheduleJob();
        BeanUtils.copyProperties(request, job);
        quartzJobRegistry.validateCode(job.getJobClass());
        if (job.getStatus() == null) {
            job.setStatus(BaseConstant.Status.STATUS_BAN);
        }

        boolean enable = BaseConstant.Status.STATUS_ENABLE.equals(job.getStatus());
        if (enable) {
            quartzJobConfigurer.schedule(job);
        }
        try {
            sysScheduleJobMapper.insert(job);
        } catch (Exception e) {
            if (enable) {
                quartzJobConfigurer.unschedule(job.getJobClass(), job.getJobGroup());
            }
            throw e;
        }
    }

    @Override
    public PageVO<GetQuartzTasksVO> getQuartzTasks(GetQuartzTasksDTO request) {
        Page<GetQuartzTasksVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = sysScheduleJobMapper.getQuartzTasks(page, request);
        PageVO<GetQuartzTasksVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());

        List<DictDataDTO> sysDictDataList = sysDictDataService.getByDictType(DictConstant.SCHEDULE_TYPE);
        Map<String, String> scheduleTypeMap = sysDictDataList.stream()
                .collect(Collectors.toMap(DictDataDTO::getValue, DictDataDTO::getLabel));

        pageVo.getRecords().forEach(item -> {
            item.setScheduleType(scheduleTypeMap.get(item.getScheduleType()));
            item.setJobClassName(quartzJobRegistry.getJobClassName(item.getJobClass()));
        });
        return pageVo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void startJob(Long id) {
        if (sysScheduleJobMapper.isStarted(id)) {
            throw new GlobalException("该任务已启动");
        }
        SysScheduleJob job = sysScheduleJobMapper.selectById(id);
        quartzJobConfigurer.schedule(job);
        try {
            sysScheduleJobMapper.startJob(id);
        } catch (Exception e) {
            quartzJobConfigurer.unschedule(job.getJobClass(), job.getJobGroup());
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void stopJob(Long id) {
        if (!sysScheduleJobMapper.isStarted(id)) {
            throw new GlobalException("该任务未启动");
        }
        SysScheduleJob job = sysScheduleJobMapper.selectById(id);
        quartzJobConfigurer.unschedule(job.getJobClass(), job.getJobGroup());
        try {
            sysScheduleJobMapper.stopJob(id);
        } catch (Exception e) {
            quartzJobConfigurer.schedule(job);
            throw e;
        }
    }

    @Override
    public GetJobVO getJob(Long id) {
        return sysScheduleJobMapper.getJob(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void editJob(EditJobDTO request) {
        SysScheduleJob oldJob = sysScheduleJobMapper.selectById(request.getId());
        if (oldJob == null) {
            throw new GlobalException("任务不存在");
        }

        SysScheduleJob newJob = new SysScheduleJob();
        BeanUtils.copyProperties(request, newJob);
        quartzJobRegistry.validateCode(newJob.getJobClass());
        if (newJob.getStatus() == null) {
            newJob.setStatus(BaseConstant.Status.STATUS_BAN);
        }
        checkJobKeyNotExists(request.getId(), newJob.getJobGroup(), newJob.getJobClass());

        boolean oldEnable = BaseConstant.Status.STATUS_ENABLE.equals(oldJob.getStatus());
        boolean newEnable = BaseConstant.Status.STATUS_ENABLE.equals(newJob.getStatus());
        boolean keyChanged = !Objects.equals(oldJob.getJobGroup(), newJob.getJobGroup())
                || !Objects.equals(oldJob.getJobClass(), newJob.getJobClass());

        // 先同步内存调度器（幂等），再更新数据库；数据库失败时回滚调度器
        if (oldEnable && (!newEnable || keyChanged)) {
            quartzJobConfigurer.unschedule(oldJob.getJobClass(), oldJob.getJobGroup());
        }
        if (newEnable) {
            quartzJobConfigurer.schedule(newJob);
        }
        try {
            sysScheduleJobMapper.update(new SysScheduleJob(), Wrappers.<SysScheduleJob>lambdaUpdate()
                    .eq(SysScheduleJob::getId, request.getId())
                    .set(SysScheduleJob::getJobName, newJob.getJobName())
                    .set(SysScheduleJob::getJobGroup, newJob.getJobGroup())
                    .set(SysScheduleJob::getStatus, newJob.getStatus())
                    .set(SysScheduleJob::getCron, newJob.getCron())
                    .set(SysScheduleJob::getJobParam, newJob.getJobParam())
                    .set(SysScheduleJob::getStartTime, newJob.getStartTime())
                    .set(SysScheduleJob::getEndTime, newJob.getEndTime())
                    .set(SysScheduleJob::getJobInterval, newJob.getJobInterval())
                    .set(SysScheduleJob::getIntervalType, newJob.getIntervalType())
                    .set(SysScheduleJob::getScheduleType, newJob.getScheduleType())
                    .set(SysScheduleJob::getRemark, newJob.getRemark())
                    .set(SysScheduleJob::getJobClass, newJob.getJobClass()));
        } catch (Exception e) {
            quartzJobConfigurer.unschedule(newJob.getJobClass(), newJob.getJobGroup());
            if (oldEnable) {
                quartzJobConfigurer.schedule(oldJob);
            }
            throw e;
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteJob(Long id) {
        SysScheduleJob job = sysScheduleJobMapper.selectById(id);
        if (job == null) {
            return;
        }
        boolean enable = BaseConstant.Status.STATUS_ENABLE.equals(job.getStatus());
        if (enable) {
            quartzJobConfigurer.unschedule(job.getJobClass(), job.getJobGroup());
        }
        try {
            sysScheduleJobMapper.deleteById(id);
            // 级联删除该任务的执行记录
            sysScheduleRecordMapper.delete(
                    Wrappers.lambdaQuery(SysScheduleRecord.class).eq(SysScheduleRecord::getJobId, id));
        } catch (Exception e) {
            if (enable) {
                quartzJobConfigurer.schedule(job);
            }
            throw e;
        }
    }

    private void checkJobKeyNotExists(String jobGroup, String jobClass) {
        checkJobKeyNotExists(null, jobGroup, jobClass);
    }

    private void checkJobKeyNotExists(Long excludeId, String jobGroup, String jobClass) {
        LambdaQueryWrapper<SysScheduleJob> wrapper = Wrappers.<SysScheduleJob>lambdaQuery()
                .eq(SysScheduleJob::getJobGroup, jobGroup)
                .eq(SysScheduleJob::getJobClass, jobClass)
                .ne(excludeId != null, SysScheduleJob::getId, excludeId);
        if (sysScheduleJobMapper.exists(wrapper)) {
            throw new GlobalException("同任务组下作业执行类已存在");
        }
    }
}
