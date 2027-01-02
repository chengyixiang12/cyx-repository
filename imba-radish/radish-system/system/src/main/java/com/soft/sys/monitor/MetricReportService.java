package com.soft.sys.monitor;

import com.soft.common.monitor.MetricSampleData;
import com.soft.sys.entity.SysMetricSample;
import com.soft.sys.mapper.SysMetricSampleMapper;
import com.soft.sys.model.vo.MetricOverviewVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * @author cyx
 * @description 指标上报接收与落库：system 作为唯一汇聚点，统一写库并刷新内存快照
 * @date 2027-01-02
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MetricReportService {

    private final SysMetricSampleMapper sampleMapper;
    private final MetricSnapshotHolder snapshotHolder;

    public void ingest(MetricSampleData data) {
        save(data, sampleMapper, snapshotHolder);
    }

    /**
     * 样本落库并刷新内存快照；本地采集与远程上报共用
     */
    public static void save(MetricSampleData data,
                            SysMetricSampleMapper mapper,
                            MetricSnapshotHolder holder) {
        if (data == null || data.getServiceName() == null || data.getServiceName().isBlank()) {
            return;
        }
        SysMetricSample sample = toEntity(data);
        try {
            mapper.insert(sample);
        } catch (DuplicateKeyException e) {
            // 重启或时钟回拨导致的重复采样，直接丢弃
            log.debug("重复采样，已忽略：{}@{} {}", data.getServiceName(), data.getInstanceId(), data.getCollectTime());
        }
        holder.update(toOverview(data, sample.getCollectTime()));
    }

    private static SysMetricSample toEntity(MetricSampleData data) {
        SysMetricSample sample = new SysMetricSample();
        sample.setServiceName(data.getServiceName().trim());
        sample.setInstanceId(data.getInstanceId() == null ? "" : data.getInstanceId().trim());
        sample.setCollectTime(data.getCollectTime() == null
                ? LocalDateTime.now()
                : LocalDateTime.parse(data.getCollectTime(), DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        sample.setCpuUsage(data.getCpuUsage());
        sample.setProcessCpuUsage(data.getProcessCpuUsage());
        sample.setHeapUsed(data.getHeapUsed());
        sample.setHeapMax(data.getHeapMax());
        sample.setNonheapUsed(data.getNonheapUsed());
        sample.setThreadsLive(data.getThreadsLive());
        sample.setThreadsBlocked(data.getThreadsBlocked());
        sample.setGcCount(data.getGcCount());
        sample.setGcPauseMs(data.getGcPauseMs());
        sample.setQps(data.getQps());
        sample.setP95Ms(data.getP95Ms());
        sample.setErrorRate(data.getErrorRate());
        sample.setPoolActive(data.getPoolActive());
        sample.setPoolPending(data.getPoolPending());
        sample.setPoolMax(data.getPoolMax());
        sample.setDiskFree(data.getDiskFree());
        return sample;
    }

    private static MetricOverviewVO toOverview(MetricSampleData data, LocalDateTime collectTime) {
        MetricOverviewVO vo = new MetricOverviewVO();
        vo.setServiceName(data.getServiceName().trim());
        vo.setInstanceId(data.getInstanceId() == null ? "" : data.getInstanceId().trim());
        vo.setCpuCount(data.getCpuCount());
        vo.setHeapMax(data.getHeapMax());
        vo.setDiskTotal(data.getDiskTotal());
        vo.setJvmVersion(data.getJvmVersion());
        vo.setOsName(data.getOsName());
        vo.setUptime(data.getUptime());

        vo.setCpuUsage(data.getCpuUsage());
        vo.setProcessCpuUsage(data.getProcessCpuUsage());
        vo.setHeapUsed(data.getHeapUsed());
        if (data.getHeapMax() != null && data.getHeapMax() > 0 && data.getHeapUsed() != null) {
            vo.setHeapUsage(Math.round(data.getHeapUsed() * 10000D / data.getHeapMax()) / 100D);
        }
        vo.setNonheapUsed(data.getNonheapUsed());
        vo.setThreadsLive(data.getThreadsLive());
        vo.setThreadsBlocked(data.getThreadsBlocked());
        vo.setGcCount(data.getGcCount());
        vo.setGcPauseMs(data.getGcPauseMs());
        vo.setQps(data.getQps());
        vo.setP95Ms(data.getP95Ms());
        vo.setErrorRate(data.getErrorRate());
        vo.setPoolActive(data.getPoolActive());
        vo.setPoolPending(data.getPoolPending());
        vo.setPoolMax(data.getPoolMax());
        vo.setDiskFree(data.getDiskFree());
        vo.setSampleTime(collectTime);
        return vo;
    }
}
