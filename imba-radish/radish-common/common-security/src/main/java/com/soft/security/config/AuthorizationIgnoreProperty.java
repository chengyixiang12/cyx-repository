package com.soft.security.config;

import com.soft.security.constant.SecurityConstant;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * 鉴权白名单（{@code spring.security.permit.url}，由 Nacos 下发）。
 *
 * <p>网关侧与业务侧沿用同一前缀，但路径不同：网关带 {@code /system} 入口前缀，
 * 业务服务为网关剥离后的原路径。本类由自动装配注册，不依赖包扫描。</p>
 *
 * @author cyx
 */
@Data
@ConfigurationProperties(prefix = SecurityConstant.PERMIT_PROPERTY_PREFIX)
public class AuthorizationIgnoreProperty {

    /**
     * 免鉴权路径（Ant 风格），默认空集合，避免未配置时启动 NPE
     */
    private List<String> url = new ArrayList<>();
}
