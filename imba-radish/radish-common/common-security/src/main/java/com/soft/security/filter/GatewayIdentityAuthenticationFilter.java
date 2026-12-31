package com.soft.security.filter;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import com.soft.security.api.GatewaySecurityUser;
import com.soft.security.api.SecurityUser;
import com.soft.security.config.AuthorizationIgnoreProperty;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 网关身份头认证过滤器。
 *
 * <p>认证由 {@code radish-gateway} 统一完成，本过滤器不解析或校验 {@code Authorization} token，
 * 只信任网关注入的 {@code X-User-Id} / {@code X-User-Name}，据此装配
 * {@link SecurityContextHolder}，供 {@code @PreAuthorize} 与业务代码使用。</p>
 *
 * <p>用户明细由业务模块可选的 {@link UserDetailsService} 提供；未提供或其返回值未实现
 * {@link SecurityUser} 时，使用 {@link GatewaySecurityUser} 建立轻量上下文，
 * 保证新业务模块「加依赖即可用」。</p>
 *
 * <p>安全前提：业务服务仅部署在内网，不对外暴露；网关会剥离客户端伪造的同名身份头。</p>
 *
 * <p>不加 {@code @Component}，由 {@code SecurityAutoConfiguration} 手动注册到 SecurityFilterChain。</p>
 *
 * @author cyx
 */
@Slf4j
public class GatewayIdentityAuthenticationFilter extends OncePerRequestFilter {

    private final ObjectProvider<UserDetailsService> userDetailsServiceProvider;

    private final AuthorizationIgnoreProperty authorizationIgnoreProperty;

    private final PathMatcher pathMatcher = new AntPathMatcher();

    public GatewayIdentityAuthenticationFilter(ObjectProvider<UserDetailsService> userDetailsServiceProvider,
                                               AuthorizationIgnoreProperty authorizationIgnoreProperty) {
        this.userDetailsServiceProvider = userDetailsServiceProvider;
        this.authorizationIgnoreProperty = authorizationIgnoreProperty;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (isPermit(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        String headerUserId = request.getHeader(GatewayIdentityConstant.HEADER_USER_ID);
        String headerUserName = request.getHeader(GatewayIdentityConstant.HEADER_USER_NAME);
        if (!StringUtils.hasText(headerUserId) && !StringUtils.hasText(headerUserName)) {
            // 无身份头：不建立上下文，交由 authorizeHttpRequests 的 authenticationEntryPoint 返回 401
            filterChain.doFilter(request, response);
            return;
        }
        if (!StringUtils.hasText(headerUserId) || !StringUtils.hasText(headerUserName)) {
            log.info("网关身份头不完整，拒绝放行: path={}", path);
            writeUnauthorized(response, ResultEnum.NOT_AUTHENTICATION);
            return;
        }
        Long userId;
        try {
            userId = Long.valueOf(headerUserId);
        } catch (NumberFormatException e) {
            log.info("网关身份头用户 ID 非法: userId={}", headerUserId);
            writeUnauthorized(response, ResultEnum.NOT_AUTHENTICATION);
            return;
        }

        SecurityUser principal = resolvePrincipal(headerUserName, userId);
        if (principal == null) {
            writeUnauthorized(response, ResultEnum.NOT_AUTHENTICATION);
            return;
        }

        try {
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            // 业务异常交给公共库的 GlobalExceptionHandler，不能被这里吞成 401
            filterChain.doFilter(request, response);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    /**
     * 解析登录主体：优先用业务模块的 UserDetailsService，并核对网关用户 ID；
     * 未配置时退化为只带身份头信息的轻量主体。
     */
    private SecurityUser resolvePrincipal(String username, Long userId) {
        UserDetailsService service = userDetailsServiceProvider.getIfAvailable();
        if (service == null) {
            return new GatewaySecurityUser(userId, username, List.of());
        }
        UserDetails details;
        try {
            details = service.loadUserByUsername(username);
        } catch (Exception e) {
            log.info("加载用户明细失败: userName={}, cause={}", username, e.getMessage());
            return null;
        }
        if (details instanceof SecurityUser securityUser) {
            if (securityUser.getId() == null || !securityUser.getId().equals(userId)) {
                log.info("网关身份头与用户身份不一致: headerUserId={}, userName={}", userId, username);
                return null;
            }
            return securityUser;
        }
        return new GatewaySecurityUser(userId, username,
                details == null ? List.of() : details.getAuthorities());
    }

    private void writeUnauthorized(HttpServletResponse response, ResultEnum resultEnum) {
        ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(), R.fail(resultEnum));
    }

    private boolean isPermit(String path) {
        if (pathMatcher.match(WebSocketConstant.INTERNAL_BASE_PATH + "/**", path)) {
            return true;
        }
        return authorizationIgnoreProperty.getUrl().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }
}
