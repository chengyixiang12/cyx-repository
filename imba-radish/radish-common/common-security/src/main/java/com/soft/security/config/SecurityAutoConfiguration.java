package com.soft.security.config;

import com.soft.common.constants.WebSocketConstant;
import com.soft.security.api.PermissionProvider;
import com.soft.security.api.SecurityFilterChainCustomizer;
import com.soft.security.api.SecurityLogoutHandler;
import com.soft.security.constant.SecurityConstant;
import com.soft.security.filter.GatewayIdentityAuthenticationFilter;
import com.soft.security.handle.AuthenticationHandler;
import com.soft.security.handle.CustomAccessDeniedHandler;
import com.soft.security.handle.DefaultLogoutSuccessHandler;
import com.soft.security.handle.SecurityExceptionHandler;
import com.soft.security.permission.CustomPermissionService;
import com.soft.security.permission.DefaultPermissionProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.context.RequestAttributeSecurityContextRepository;

/**
 * Spring Security 公共内核自动装配。
 *
 * <p>业务模块只需在 POM 引入 {@code common-security} 即获得完整能力：无状态过滤器链、
 * 网关身份头认证、方法级权限（{@code @PreAuthorize}）、统一认证/授权异常响应。
 * 业务能力通过 {@code com.soft.security.api} 下的 SPI 反向注入，内核不依赖任何业务模块。</p>
 *
 * <p>刻意不引 spring-security 的网关 / WS 服务不依赖本模块，classpath 保持干净。</p>
 *
 * @author cyx
 */
@AutoConfiguration(beforeName = "org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration")
@ConditionalOnClass({SecurityFilterChain.class, EnableWebSecurity.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(AuthorizationIgnoreProperty.class)
public class SecurityAutoConfiguration {

    /**
     * BCrypt 强哈希密码编码器
     */
    @Bean
    @ConditionalOnMissingBean(PasswordEncoder.class)
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * AuthenticationManager，由 {@link AuthenticationConfiguration} 自动装配
     * 业务模块的 {@link UserDetailsService} 与 {@link PasswordEncoder}
     */
    @Bean
    @ConditionalOnMissingBean(AuthenticationManager.class)
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    @Bean
    @ConditionalOnMissingBean(AuthenticationEntryPoint.class)
    public AuthenticationHandler authenticationHandler() {
        return new AuthenticationHandler();
    }

    @Bean
    @ConditionalOnMissingBean(AccessDeniedHandler.class)
    public CustomAccessDeniedHandler customAccessDeniedHandler() {
        return new CustomAccessDeniedHandler();
    }

    /**
     * 认证/授权异常统一响应。@RestControllerAdvice 由 @Bean 注册同样会被 MVC 的
     * ControllerAdviceBean 扫描机制识别。
     */
    @Bean
    public SecurityExceptionHandler securityExceptionHandler() {
        return new SecurityExceptionHandler();
    }

    /**
     * 未注册业务权限数据实现时的兜底：视为未配置权限数据，{@code @PreAuthorize} 放行
     */
    @Bean
    @ConditionalOnMissingBean(PermissionProvider.class)
    public DefaultPermissionProvider defaultPermissionProvider() {
        return new DefaultPermissionProvider();
    }

    /**
     * 方法级权限判定 Bean，名称固定为 {@code cps}
     */
    @Bean(SecurityConstant.PERMISSION_SERVICE_BEAN_NAME)
    public CustomPermissionService customPermissionService(PermissionProvider permissionProvider) {
        return new CustomPermissionService(permissionProvider);
    }

    /**
     * 无状态过滤器链：白名单放行、内部接口放行、其余全部认证
     */
    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain filterChain(HttpSecurity http,
                                           AuthorizationIgnoreProperty authorizationIgnoreProperty,
                                           ObjectProvider<UserDetailsService> userDetailsService,
                                           ObjectProvider<SecurityLogoutHandler> logoutHandlers,
                                           ObjectProvider<SecurityFilterChainCustomizer> customizers,
                                           AuthenticationEntryPoint authenticationEntryPoint,
                                           AccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                // 前后端分离：禁用表单登录、HTTP Basic、CSRF
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .csrf(AbstractHttpConfigurer::disable)

                // 无状态会话 — 认证由网关完成，服务端不维护 HttpSession
                .sessionManagement(conf -> conf.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // 安全上下文存入 Request 属性（匹配无状态模式）
                .securityContext(context -> context
                        .securityContextRepository(new RequestAttributeSecurityContextRepository()))

                // 响应头：允许 iframe
                .headers(headers -> headers
                        .frameOptions(HeadersConfigurer.FrameOptionsConfig::disable))

                .authorizeHttpRequests(auth -> auth
                        // 服务间内网接口（网关不对外路由 /internal/**），由 WS 服务传递已鉴权的 userId/deviceType
                        .requestMatchers(WebSocketConstant.INTERNAL_BASE_PATH + "/**").permitAll()
                        .requestMatchers(authorizationIgnoreProperty.getUrl().toArray(String[]::new)).permitAll()
                        .anyRequest().authenticated()
                )

                .exceptionHandling(exc -> exc
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler)
                )

                .logout(logout -> logout
                        .logoutUrl(SecurityConstant.LOGOUT_URL)
                        .logoutSuccessHandler(resolveLogoutSuccessHandler(logoutHandlers))
                )

                .addFilterBefore(
                        new GatewayIdentityAuthenticationFilter(userDetailsService, authorizationIgnoreProperty),
                        UsernamePasswordAuthenticationFilter.class);

        // 业务模块扩展点（如 system 的登录日志 Filter），按 @Order 顺序执行
        customizers.orderedStream().forEach(customizer -> customizer.customize(http));

        return http.build();
    }

    /**
     * 有业务登出清理实现则委派给它，否则只返回统一成功响应
     */
    private LogoutSuccessHandler resolveLogoutSuccessHandler(ObjectProvider<SecurityLogoutHandler> logoutHandlers) {
        SecurityLogoutHandler handler = logoutHandlers.orderedStream().findFirst().orElse(null);
        if (handler == null) {
            return new DefaultLogoutSuccessHandler();
        }
        return handler::onLogoutSuccess;
    }
}
