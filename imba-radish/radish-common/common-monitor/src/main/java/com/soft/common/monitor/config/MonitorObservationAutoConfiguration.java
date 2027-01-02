package com.soft.common.monitor.config;

import com.soft.common.constants.MonitorConstant;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.observation.DefaultMeterObservationHandler;
import io.micrometer.observation.GlobalObservationConvention;
import io.micrometer.observation.ObservationFilter;
import io.micrometer.observation.ObservationPredicate;
import io.micrometer.observation.ObservationRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.context.annotation.Bean;

import java.lang.reflect.Field;
import java.util.Collection;

/**
 * ObservationRegistry 计量处理器补偿装配。
 *
 * <p>Spring Boot 4.0.7 的 Servlet（WebMvc）应用中，{@code ObservationRegistryPostProcessor}
 * 可能早于 {@code observationRegistry} 完成注册，导致 registry 上没有任何 handler，
 * {@code ServerHttpObservationFilter} 产生的 Observation 退化为 Noop，
 * {@code http.server.requests} 永远不会生成，监控的 QPS / 错误率 / P95 恒为 0。</p>
 *
 * <p>本配置在常规 Bean 阶段主动把 {@link DefaultMeterObservationHandler} 以及容器中的
 * {@link ObservationPredicate}、{@link ObservationFilter}、{@link GlobalObservationConvention}
 * 挂到 {@link ObservationRegistry}，绕开 BeanPostProcessor 时机问题。
 * 若 registry 已具备计量 handler（如 WebFlux 网关或 BPP 正常工作的应用），则直接跳过，
 * 保证幂等、不重复计时。</p>
 *
 * <p>通过 {@code AutoConfiguration.imports} 装配，system / websocket / business / gateway
 * 引入 common-monitor 后自动生效；配置类不在组件扫描路径内，不会重复注册。</p>
 *
 * @author cyx
 */
@Slf4j
@AutoConfiguration(afterName = {
        "org.springframework.boot.micrometer.observation.autoconfigure.ObservationAutoConfiguration",
        "org.springframework.boot.micrometer.metrics.autoconfigure.MetricsAutoConfiguration"
})
@ConditionalOnClass({ObservationRegistry.class, MeterRegistry.class, DefaultMeterObservationHandler.class})
public class MonitorObservationAutoConfiguration {

    @Bean(MonitorConstant.OBSERVATION_SETUP_BEAN_NAME)
    @ConditionalOnBean({ObservationRegistry.class, MeterRegistry.class})
    public ObservationSetup monitorObservationSetup(
            ObservationRegistry observationRegistry,
            MeterRegistry meterRegistry,
            ObjectProvider<DefaultMeterObservationHandler> meterObservationHandlers,
            ObjectProvider<ObservationPredicate> predicates,
            ObjectProvider<ObservationFilter> filters,
            ObjectProvider<GlobalObservationConvention<?>> conventions) {
        ObservationRegistry.ObservationConfig config = observationRegistry.observationConfig();
        if (hasMeterHandler(config)) {
            return new ObservationSetup();
        }

        DefaultMeterObservationHandler handler = meterObservationHandlers.getIfAvailable(
                () -> new DefaultMeterObservationHandler(meterRegistry));
        config.observationHandler(handler);
        predicates.orderedStream().forEach(config::observationPredicate);
        filters.orderedStream().forEach(config::observationFilter);
        conventions.orderedStream().forEach(convention -> config.observationConvention(convention));
        log.info("已补偿装配 ObservationRegistry 计量处理器，恢复 http.server.requests 采集");
        return new ObservationSetup();
    }

    /**
     * Micrometer 的 {@code ObservationConfig#getObservationHandlers()} 非 public，
     * 仅用反射做幂等判断，避免 BPP 正常工作的应用重复挂接导致指标翻倍。
     */
    private static boolean hasMeterHandler(ObservationRegistry.ObservationConfig config) {
        try {
            Field field = ObservationRegistry.ObservationConfig.class.getDeclaredField("observationHandlers");
            field.setAccessible(true);
            Collection<?> handlers = (Collection<?>) field.get(config);
            return handlers.stream().anyMatch(DefaultMeterObservationHandler.class::isInstance);
        } catch (Exception e) {
            log.warn("无法读取 ObservationRegistry 处理器列表，跳过补偿装配：{}", e.getMessage());
            return true;
        }
    }

    /**
     * 仅作为装配完成标记，不承载业务逻辑
     */
    public static final class ObservationSetup {
    }
}
