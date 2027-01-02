package com.soft.common.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 免鉴权路径标记（{@code spring.security.permit.url}，由 Nacos 下发）。
 *
 * <p>认证改由网关统一完成后，本类不再用于 URL 放行或身份头过滤：业务服务的过滤器链
 * 已是 {@code anyRequest().permitAll()}，身份头过滤器只依据头本身装配上下文。
 * 当前用途是供 {@link Knife4jConfig} 标记接口文档中的 Authorization 参数。</p>
 *
 * <p>与网关侧并非同一前缀：网关的 {@code AuthorizationIgnoreProperty} 用
 * {@code security.permit}（无 {@code spring.}），此处为 {@code spring.security.permit}。
 * 由 component scan（{@code com.soft.common}）注册，未配置时 url 为空集合。</p>
 *
 * @author cyx
 */
@Component
@Data
@ConfigurationProperties(prefix = "spring.security.permit")
public class AuthorizationIgnoreProperty {

    /**
     * 免鉴权路径（Ant 风格），默认空集合，避免未配置时启动 NPE
     */
    private List<String> url = new ArrayList<>();
}
