package com.soft.common.monitor;

import com.soft.common.constants.MonitorConstant;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.PostExchange;

/**
 * {@code radish-system} 的 {@code /actuator/collect} 指标上报端点契约。
 *
 * <p>由 {@code com.soft.common.http.HttpServiceClientFactory} 生成声明式代理，
 * 服务实例经 {@code ServiceDiscoveryInterceptor} 解析。契约放在 common 而非
 * {@code system-api}，是因为公共自动装配组件需要直接引用它，避免 common 反向依赖 system-api。</p>
 *
 * @author cyx
 */
public interface MonitorReportApi {

    @PostExchange(value = MonitorConstant.COLLECT_PATH, contentType = "application/json;charset=UTF-8")
    void collect(@RequestHeader(MonitorConstant.REPORT_TOKEN_HEADER) String token,
                 @RequestBody MetricSampleData data);
}
