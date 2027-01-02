package com.soft.common.monitor.config;

import com.soft.common.constants.MonitorConstant;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.observation.DefaultMeterObservationHandler;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationHandler;
import io.micrometer.observation.ObservationRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证 Boot 4 下 ObservationRegistry 的计量处理器补偿装配
 *
 * @author cyx
 */
class MonitorObservationAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(MonitorObservationAutoConfiguration.class))
            .withUserConfiguration(RegistryFixture.class);

    @Test
    void shouldBindMeterHandlerWhenRegistryHasNone() {
        contextRunner.run(context -> {
            assertThat(context).hasBean(MonitorConstant.OBSERVATION_SETUP_BEAN_NAME);
            ObservationRegistry registry = context.getBean(ObservationRegistry.class);

            Observation.start("http.server.requests", registry).stop();
            MeterRegistry meterRegistry = context.getBean(MeterRegistry.class);
            assertThat(meterRegistry.find("http.server.requests").timer()).isNotNull();
            assertThat(meterRegistry.find("http.server.requests").timer().count()).isEqualTo(1);
        });
    }

    @Test
    void shouldNotDuplicateHandlerWhenAlreadyBound() {
        contextRunner.withUserConfiguration(PreBoundHandlerFixture.class).run(context -> {
            ObservationRegistry registry = context.getBean(ObservationRegistry.class);

            Observation.start("http.server.requests", registry).stop();
            MeterRegistry meterRegistry = context.getBean(MeterRegistry.class);
            assertThat(meterRegistry.find("http.server.requests").timer().count()).isEqualTo(1);
        });
    }

    @Configuration(proxyBeanMethods = false)
    static class RegistryFixture {

        @Bean
        ObservationRegistry observationRegistry() {
            return ObservationRegistry.create();
        }

        @Bean
        MeterRegistry meterRegistry() {
            return new SimpleMeterRegistry();
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class PreBoundHandlerFixture {

        @Bean
        ObservationHandler<Observation.Context> existingMeterHandler(MeterRegistry meterRegistry) {
            return new DefaultMeterObservationHandler(meterRegistry);
        }
    }
}
