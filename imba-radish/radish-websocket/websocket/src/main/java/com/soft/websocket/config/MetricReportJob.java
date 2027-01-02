package com.soft.websocket.config;

import com.soft.common.monitor.InstanceIdUtil;
import com.soft.common.monitor.MetricReportProperties;
import com.soft.common.monitor.MetricSampler;
import com.soft.common.monitor.MonitorReportApi;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * @author cyx
 * @description radish-websocket 定时采集并上报指标到 radish-system 的 /actuator/collect
 */
@Slf4j
@Component
@ConditionalOnProperty(prefix = "radish.monitor.report", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MetricReportJob {

    private final MeterRegistry meterRegistry;
    private final MetricSampler sampler = new MetricSampler();
    private final MetricReportProperties properties;
    private final MonitorReportApi monitorReportApi;
    private final String serviceName;
    private final String instanceId;

    public MetricReportJob(MeterRegistry meterRegistry,
                           MetricReportProperties properties,
                           MonitorReportApi monitorReportApi,
                           Environment environment) {
        this.meterRegistry = meterRegistry;
        this.properties = properties;
        this.monitorReportApi = monitorReportApi;
        this.serviceName = environment.getProperty("spring.application.name", "unknown");
        this.instanceId = InstanceIdUtil.resolve(environment);
    }

    @Scheduled(fixedDelayString = "${radish.monitor.report.interval-ms:30000}",
            initialDelayString = "${radish.monitor.report.initial-delay-ms:10000}")
    public void report() {
        try {
            var data = sampler.sample(meterRegistry);
            data.setServiceName(serviceName);
            data.setInstanceId(instanceId);
            String token = properties.getToken() == null ? "" : properties.getToken();
            monitorReportApi.collect(token, data);
        } catch (Exception e) {
            log.error("指标上报 {} 失败", serviceName, e);
        }
    }
}
