package com.soft.common.constants;

/**
 * @author cyx
 * @description 多模块监控上报常量
 * @date 2027-01-02
 */
public final class MonitorConstant {

    private MonitorConstant() {
    }

    /**
     * 统一接收与展示监控指标的服务名
     */
    public static final String SYSTEM_SERVICE_NAME = "radish-system";

    /**
     * 指标上报内部端点
     */
    public static final String COLLECT_PATH = "/actuator/collect";

    /**
     * 服务间上报校验令牌请求头
     */
    public static final String REPORT_TOKEN_HEADER = "X-Monitor-Report-Token";

    /**
     * 采样间隔（毫秒）
     */
    public static final long SAMPLING_INTERVAL_MS = 30_000L;

    /**
     * 存量历史数据归入的默认实例标识
     */
    public static final String DEFAULT_INSTANCE_ID = "";

    /**
     * ObservationRegistry 计量处理器补偿装配 Bean 名称
     */
    public static final String OBSERVATION_SETUP_BEAN_NAME = "monitorObservationSetup";
}
