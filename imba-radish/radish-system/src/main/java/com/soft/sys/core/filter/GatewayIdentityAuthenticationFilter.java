package com.soft.sys.core.filter;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.constants.WebSocketConstant;
import com.soft.common.enums.ResultEnum;
import com.soft.common.resultapi.R;
import com.soft.common.utils.ResponseUtil;
import com.soft.sys.model.dto.UserDTO;
import com.soft.sys.properties.AuthorizationIgnoreProperty;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jetbrains.annotations.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.util.AntPathMatcher;
import org.springframework.util.PathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 网关身份头认证过滤器。
 *
 * <p>认证由 {@code radish-gateway} 统一完成，本过滤器不再解析或校验 {@code Authorization} token，
 * 只信任网关注入的 {@code X-User-Id} / {@code X-User-Name}，并据此加载角色/权限信息装配
 * {@link SecurityContextHolder}，供 {@code @PreAuthorize} 与业务代码使用。</p>
 *
 * <p>安全前提：业务服务仅部署在内网，不对外暴露；网关会剥离客户端伪造的同名身份头。</p>
 *
 * <p>不加 {@code @Component}，由 {@code SecurityConfig} 手动注册到 SecurityFilterChain。</p>
 *
 * @author cyx
 */
@Slf4j
public class GatewayIdentityAuthenticationFilter extends OncePerRequestFilter {

    private final UserDetailsService userDetailsService;

    private final AuthorizationIgnoreProperty authorizationIgnoreProperty;

    private final PathMatcher pathMatcher = new AntPathMatcher();

    public GatewayIdentityAuthenticationFilter(UserDetailsService userDetailsService,
                                               AuthorizationIgnoreProperty authorizationIgnoreProperty) {
        this.userDetailsService = userDetailsService;
        this.authorizationIgnoreProperty = authorizationIgnoreProperty;
    }

    @Override
    protected void doFilterInternal(@NotNull HttpServletRequest request, @NotNull HttpServletResponse response,
                                    @NotNull FilterChain filterChain) throws ServletException, IOException {
        String path = request.getRequestURI();
        String contextPath = request.getContextPath();
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        if (isPermit(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            String headerUserId = request.getHeader(GatewayIdentityConstant.HEADER_USER_ID);
            String headerUserName = request.getHeader(GatewayIdentityConstant.HEADER_USER_NAME);
            if (StringUtils.isBlank(headerUserId) && StringUtils.isBlank(headerUserName)) {
                // 无身份头：不建立上下文，交由 authorizeHttpRequests 的 authenticationEntryPoint 返回 401
                filterChain.doFilter(request, response);
                return;
            }
            if (StringUtils.isBlank(headerUserId) || StringUtils.isBlank(headerUserName)) {
                log.info("网关身份头不完整，拒绝放行: path={}", path);
                ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(),
                        R.fail(ResultEnum.NOT_AUTHENTICATION));
                return;
            }
            Long userId;
            try {
                userId = Long.valueOf(headerUserId);
            } catch (NumberFormatException e) {
                log.info("网关身份头用户 ID 非法: userId={}", headerUserId);
                ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(),
                        R.fail(ResultEnum.NOT_AUTHENTICATION));
                return;
            }
            UserDTO user = (UserDTO) userDetailsService.loadUserByUsername(headerUserName);
            if (user.getId() == null || !user.getId().equals(userId)) {
                log.info("网关身份头与用户身份不一致: headerUserId={}, userName={}", userId, headerUserName);
                ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(),
                        R.fail(ResultEnum.NOT_AUTHENTICATION));
                return;
            }
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);
            filterChain.doFilter(request, response);
        } catch (Exception e) {
            log.error("网关身份解析失败: {}", e.getMessage());
            SecurityContextHolder.clearContext();
            ResponseUtil.writeMsg(response, HttpStatus.UNAUTHORIZED.value(),
                    R.fail(ResultEnum.NOT_AUTHENTICATION));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private boolean isPermit(String path) {
        if (pathMatcher.match(WebSocketConstant.INTERNAL_BASE_PATH + "/**", path)) {
            return true;
        }
        return authorizationIgnoreProperty.getUrl().stream()
                .anyMatch(pattern -> pathMatcher.match(pattern, path));
    }
}
