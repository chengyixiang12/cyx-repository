package com.soft.common.monitor;

import lombok.Data;

/**
 * @author cyx
 * @description 一次 30 秒窗口的指标样本，供各服务本地采集与跨服务上报共用
 * @date 2027-01-02
 */
@Data
public class MetricSampleData {

    /**
     * 采样时间（ISO_LOCAL_DATE_TIME 格式）
     */
    private String collectTime;

    /**
     * 服务名
     */
    private String serviceName;

    /**
     * 实例标识（ip:port）
     */
    private String instanceId;

    private Integer cpuCount;
    private String jvmVersion;
    private String osName;
    private Long uptime;
    private Long diskTotal;

    private Double cpuUsage;
    private Double processCpuUsage;
    private Long heapUsed;
    private Long heapMax;
    private Long nonheapUsed;
    private Integer threadsLive;
    private Integer threadsBlocked;
    private Integer gcCount;
    private Integer gcPauseMs;
    private Double qps;
    private Integer p95Ms;
    private Double errorRate;
    private Integer poolActive;
    private Integer poolPending;
    private Integer poolMax;
    private Long diskFree;
}
