package com.soft.common.mybatis;

import com.baomidou.mybatisplus.autoconfigure.MybatisPlusPropertiesCustomizer;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * MyBatis-Plus 公共自动装配（仅引入 mybatis-plus starter 的服务生效）。
 *
 * <p>提供三部分通用能力：
 * <ul>
 *   <li>{@link MybatisPlusInterceptor} 分页插件（{@code PaginationInnerInterceptor}）；</li>
 *   <li>{@link MetaObjectHandler} 审计字段自动填充（{@link CommonMetaObjectHandler}）；</li>
 *   <li>{@code MybatisPlusPropertiesCustomizer}：多 jar 场景下单 {@code classpath:} 前缀只扫描首个
 *       classpath 根，可能漏掉依赖 jar 内的 Mapper XML；这里把默认的
 *       {@code classpath:/mapper/**}{@code /*.xml} 替换为 {@code classpath*:/mapper/**}{@code /*.xml}，
 *       保证 system / workflow 等模块的 XML 都能被加载，无需改各环境 Nacos 配置。</li>
 * </ul>
 * Mapper 接口包扫描（{@code @MapperScan}）属于各服务自身拓扑，仍由业务服务启动类声明。</p>
 *
 * @author cyx
 */
@AutoConfiguration
@ConditionalOnClass({MybatisPlusInterceptor.class, MetaObjectHandler.class, MybatisPlusPropertiesCustomizer.class})
public class CommonMybatisAutoConfiguration {

    /**
     * 单 classpath 前缀默认位置，多 jar 下会漏扫依赖 jar，统一由 classpath* 替换
     */
    private static final String LEGACY_MAPPER_LOCATION = "classpath:/mapper/**/*.xml";

    /**
     * 跨 jar 的 Mapper XML 位置
     */
    private static final String ALL_JAR_MAPPER_LOCATION = "classpath*:/mapper/**/*.xml";

    @Bean
    @ConditionalOnMissingBean(MybatisPlusInterceptor.class)
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }

    @Bean
    @ConditionalOnMissingBean(MetaObjectHandler.class)
    public MetaObjectHandler metaObjectHandler() {
        return new CommonMetaObjectHandler();
    }

    @Bean
    public MybatisPlusPropertiesCustomizer mapperLocationsCustomizer() {
        return properties -> {
            String[] existing = properties.getMapperLocations();
            List<String> locations = new ArrayList<>();
            if (existing != null) {
                Arrays.stream(existing)
                        .filter(location -> location != null && !LEGACY_MAPPER_LOCATION.equals(location))
                        .forEach(locations::add);
            }
            if (!locations.contains(ALL_JAR_MAPPER_LOCATION)) {
                locations.add(ALL_JAR_MAPPER_LOCATION);
            }
            properties.setMapperLocations(locations.toArray(String[]::new));
        };
    }
}
