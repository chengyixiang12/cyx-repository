package com.soft.sys.core.security;

import com.soft.security.api.SecurityFilterChainCustomizer;
import com.soft.security.filter.GatewayIdentityAuthenticationFilter;
import com.soft.sys.core.filter.LoginLogFilter;
import com.soft.sys.event.SysLogPublisher;
import com.soft.common.config.RadishLogProperty;
import lombok.RequiredArgsConstructor;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.stereotype.Component;

/**
 * 把 system 专属的登录日志过滤器挂到公共过滤器链上。
 *
 * <p>登录日志属于 system 服务的业务能力，不进 common-security；通过 SPI 在公共链
 * 注册完 {@link GatewayIdentityAuthenticationFilter} 之后追加，保证过滤器顺序不变。</p>
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class LoginLogFilterCustomizer implements SecurityFilterChainCustomizer {

    private final SysLogPublisher sysLogProduce;

    private final RadishLogProperty radishLogProperty;

    @Override
    public void customize(HttpSecurity http) {
        http.addFilterBefore(new LoginLogFilter(sysLogProduce, radishLogProperty),
                GatewayIdentityAuthenticationFilter.class);
    }
}
