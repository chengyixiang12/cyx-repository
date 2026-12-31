package com.soft.security.api;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/**
 * 过滤器链扩展 SPI：业务模块可在此基础上追加自己的 Filter 或调整规则。
 *
 * <p>在公共内核注册完 {@code GatewayIdentityAuthenticationFilter} 之后按 {@code @Order} 顺序调用，
 * 因此扩展点里可以用 {@code addFilterBefore(..., GatewayIdentityAuthenticationFilter.class)}。</p>
 *
 * @author cyx
 */
public interface SecurityFilterChainCustomizer {

    /**
     * 定制过滤器链
     *
     * @param http HttpSecurity
     */
    void customize(HttpSecurity http);
}
