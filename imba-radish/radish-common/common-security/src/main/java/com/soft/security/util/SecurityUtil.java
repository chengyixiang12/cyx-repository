package com.soft.security.util;

import com.soft.common.constants.BaseConstant;
import com.soft.security.api.SecurityUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

/**
 * 安全上下文工具。
 *
 * <p>安全上下文中的主体由各模块注册的 {@link com.soft.security.api.PrincipalResolver}
 * 装配，不保证是某个具体业务用户类型。业务代码应只按 {@link SecurityUser} 契约读取
 * {@code getId()} / {@code getUsername()} / {@code getAuthorities()}，
 * 不要强转为业务 DTO；需要密码等敏感字段时请直接查用户库。</p>
 *
 * @author cyx
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /**
     * 从上下文获取登录主体（始终按 {@link SecurityUser} 契约返回）
     *
     * @return 登录主体，未登录返回 null
     */
    public static SecurityUser getUserInfo() {
        return Optional.of(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getPrincipal)
                .filter(SecurityUser.class::isInstance)
                .map(SecurityUser.class::cast)
                .orElse(null);
    }

    /**
     * 从上下文获取用户角色编码
     *
     * @return 角色编码集合
     */
    public static List<String> getRoleCodes() {
        return Optional.of(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getAuthorities)
                .map(authorities -> authorities.stream()
                        .map(GrantedAuthority::getAuthority)
                        .toList())
                .orElseGet(List::of);
    }

    /**
     * 是否是管理员
     *
     * @return true 表示管理员
     */
    public static boolean isAdmin() {
        return getRoleCodes().contains(BaseConstant.Role.MANAGER_ROLE_CODE);
    }
}
