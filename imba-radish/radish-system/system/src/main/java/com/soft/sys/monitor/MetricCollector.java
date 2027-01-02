package com.soft.sys.monitor;

import com.soft.common.constants.MonitorConstant;
import com.soft.common.monitor.InstanceIdUtil;
import com.soft.common.monitor.MetricSampleData;
import com.soft.common.monitor.MetricSampler;
import com.soft.sys.mapper.SysMetricSampleMapper;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @author cyx
 * @description system 自身的指标采集器：每 30 秒采样并落库，同时刷新内存快照
 * <p>
 * 采集逻辑复用 common 的 {@link MetricSampler}，与其他服务上报保持同一套口径；
 * 接收其他服务上报见 {@link MetricReportService}。
 * </p>
 * @date 2026-11-05
 */
@Slf4j
@Component
public class MetricCollector {

    private final MetricSampler sampler = new MetricSampler();
    private final MeterRegistry meterRegistry;
    private final SysMetricSampleMapper sysMetricSampleMapper;
    private final MetricSnapshotHolder snapshotHolder;
    private final String serviceName = MonitorConstant.SYSTEM_SERVICE_NAME;
    private final String instanceId;

    public MetricCollector(MeterRegistry meterRegistry,
                           SysMetricSampleMapper sysMetricSampleMapper,
                           MetricSnapshotHolder snapshotHolder,
                           Environment environment) {
        this.meterRegistry = meterRegistry;
        this.sysMetricSampleMapper = sysMetricSampleMapper;
        this.snapshotHolder = snapshotHolder;
        this.instanceId = InstanceIdUtil.resolve(environment);
    }

    @Scheduled(fixedRate = MonitorConstant.SAMPLING_INTERVAL_MS, initialDelay = 10_000)
    public void collect() {
        try {
            MetricSampleData data = sampler.sample(meterRegistry);
            data.setServiceName(serviceName);
            data.setInstanceId(instanceId);
            MetricReportService.save(data, sysMetricSampleMapper, snapshotHolder);
        } catch (DuplicateKeyException e) {
            log.debug("采样时间重复，已忽略", e);
        } catch (Exception e) {
            // 采集失败不能影响业务线程，也不能让调度任务停止
            log.error("采集监控指标失败", e);
        }
    }
}
