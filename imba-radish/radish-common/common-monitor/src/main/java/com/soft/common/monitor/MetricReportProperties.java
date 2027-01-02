package com.soft.common.monitor;

import com.soft.common.constants.MonitorConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @author cyx
 * @description 多模块监控上报配置
 * @date 2027-01-02
 */
@Data
@ConfigurationProperties(prefix = "radish.monitor.report")
public class MetricReportProperties {

    /**
     * 是否启用指标上报；system 本地采集落库，需在自身配置中关闭
     */
    private boolean enabled = true;

    /**
     * 上报间隔（毫秒）
     */
    private long intervalMs = MonitorConstant.SAMPLING_INTERVAL_MS;

    /**
     * 首次上报延迟（毫秒）
     */
    private long initialDelayMs = 10_000L;

    /**
     * 接收指标的服务名
     */
    private String systemServiceName = MonitorConstant.SYSTEM_SERVICE_NAME;

    /**
     * 服务间上报校验令牌；为空时不校验，生产建议在 Nacos 的 radish-common.yml 中配置
     */
    private String token = "";
}
