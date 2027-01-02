package com.soft.websocket.config;

import com.soft.common.constants.MonitorConstant;
import com.soft.common.http.HttpServiceClientFactory;
import com.soft.common.monitor.MetricReportProperties;
import com.soft.common.monitor.MonitorReportApi;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalancerClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author cyx
 * @description radish-websocket 指标上报契约代理装配
 * <p>上报行为由本模块显式声明，不放 common 自动装配，避免公共库承担业务调度。</p>
 */
@Configuration
@EnableConfigurationProperties(MetricReportProperties.class)
@ConditionalOnProperty(prefix = "radish.monitor.report", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MetricReportConfig {

    @Bean
    public MonitorReportApi monitorReportApi(LoadBalancerClient loadBalancerClient) {
        return HttpServiceClientFactory.create(MonitorReportApi.class, loadBalancerClient,
                MonitorConstant.SYSTEM_SERVICE_NAME, "");
    }
}
