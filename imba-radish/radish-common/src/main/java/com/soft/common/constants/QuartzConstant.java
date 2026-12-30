package com.soft.common.constants;

/**
 * 定时任务相关常量
 */
public final class QuartzConstant {

    private QuartzConstant() {
    }

    /**
     * Nmap 扫描任务执行类标识
     */
    public static final String JOB_CODE_NMAP_SCAN = "nmapScan";

    /**
     * 修改主键任务执行类标识
     */
    public static final String JOB_CODE_UPDATE_PRIMARY_KEY = "updatePrimaryKey";

    /**
     * 全局任务执行监听器名称
     */
    public static final String JOB_LISTENER_NAME = "LoggingJobListener";

    /**
     * MDC 键：任务名称
     */
    public static final String MDC_JOB_NAME = "jobName";

    /**
     * MDC 键：任务组
     */
    public static final String MDC_JOB_GROUP = "jobGroup";

    /**
     * MDC 键：触发时间
     */
    public static final String MDC_FIRE_TIME = "fireTime";

    /**
     * MDC 键：执行记录主键
     */
    public static final String MDC_RECORD_ID = "recordId";

    /**
     * MDC 键：日志收集标记
     */
    public static final String MDC_LOG_COLLECT_FLAG = "job.log.collect";

    /**
     * 日志收集标记值：开启
     */
    public static final String LOG_COLLECT_ENABLE = "1";

    /**
     * 单条任务执行日志最大收集长度（超过后截断，防止长任务撑爆内存）
     */
    public static final int MAX_COLLECTED_LOG_LENGTH = 64 * 1024;
}
