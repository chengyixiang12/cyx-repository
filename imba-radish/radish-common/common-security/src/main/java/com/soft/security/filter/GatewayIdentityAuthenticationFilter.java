package com.soft.security.filter;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import com.soft.security.api.PrincipalResolver;
import com.soft.security.api.SecurityUser;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 网关身份头认证过滤器。
 *
 * <p>认证由 {@code radish-gateway} 统一完成，本过滤器不解析或校验 {@code Authorization} token，
 * 只信任网关注入的 {@code X-User-Id} / {@code X-User-Name}，据此装配
 * {@link SecurityContextHolder}，供 {@code @PreAuthorize} 与业务代码使用。</p>
 *
 * <p>主体解析统一由业务模块注册的 {@link PrincipalResolver} 完成（按 username 读取共享主体缓存并核对不可变 userId），
 * 不再调用 {@code UserDetailsService#loadUserByUsername(String)}；未注册解析器时直接 401，
 * 避免以空角色轻量主体放行带来的越权风险。</p>
 *
 * <p>安全前提：业务服务仅部署在内网、不对外暴露，网关会剥离客户端伪造的同名身份头。
 * URL 层已全部放行，本过滤器只依据这两个头装配上下文（半截或非法头直接拒绝），
 * 不做二次认证判定，内网隔离成为唯一硬边界；
 * 若端口被绕过网关直连，伪造 {@code X-User-Id} + {@code X-User-Name} 即可冒充任意用户。</p>
 *
 * <p>不加 {@code @Component}，由 {@code SecurityAutoConfiguration} 手动注册到 SecurityFilterChain。</p>
 *
 * @author cyx
 */
@Slf4j
public class GatewayIdentityAuthenticationFilter extends OncePerRequestFilter {

    private final ObjectProvider<PrincipalResolver> principalResolverProvider;

    public GatewayIdentityAuthenticationFilter(ObjectProvider<PrincipalResolver> principalResolverProvider) {
        this.principalResolverProvider = principalResolverProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String headerUserId = request.getHeader(GatewayIdentityConstant.HEADER_USER_ID);
        String headerUserName = request.getHeader(GatewayIdentityConstant.HEADER_USER_NAME);
        if (!StringUtils.hasText(headerUserId) && !StringUtils.hasText(headerUserName)) {
            // 无身份头（如网关白名单剥离后、服务间直连）：不建立上下文，URL 层已全部放行
            filterChain.doFilter(request, response);
            return;
        }
        if (!StringUtils.hasText(headerUserId) || !StringUtils.hasText(headerUserName)) {
            log.info("网关身份头不完整，拒绝放行: path={}", request.getRequestURI());
            writeUnauthorized(response);
            return;
        }
        Long userId;
        try {
            userId = Long.valueOf(headerUserId);
        } catch (NumberFormatException e) {
            log.info("网关身份头用户 ID 非法: userId={}", headerUserId);
            writeUnauthorized(response);
            return;
        }

        SecurityUser principal = resolvePrincipal(headerUserName, userId);
        if (principal == null) {
            writeUnauthorized(response);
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
     * 解析登录主体：仅使用业务模块注册的 PrincipalResolver，按不可变 userId 装配上下文。
     */
    private SecurityUser resolvePrincipal(String username, Long userId) {
        PrincipalResolver resolver = principalResolverProvider.orderedStream().findFirst().orElse(null);
        if (resolver == null) {
            log.info("未注册主体解析器，拒绝放行: userId={}, userName={}", userId, username);
            return null;
        }
        try {
            SecurityUser principal = resolver.resolve(userId, username);
            if (principal == null) {
                log.info("主体解析未找到用户: userId={}, userName={}", userId, username);
            }
            return principal;
        } catch (Exception e) {
            log.info("解析用户主体失败: userId={}, userName={}, cause={}", userId, username, e.getMessage());
            return null;
        }
    }

    private void writeUnauthorized(HttpServletResponse response) {
        ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(), R.fail(ResultEnum.NOT_AUTHENTICATION));
    }
}
