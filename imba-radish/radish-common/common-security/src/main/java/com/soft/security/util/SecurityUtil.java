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
 * <p>{@link #getUserInfo()} 为泛型方法：业务模块可直接把返回值赋给自己的登录用户类型
 * （如 {@code UserDTO user = SecurityUtil.getUserInfo()}），无目标类型时按
 * {@link SecurityUser} 契约推断，可直接取 {@code getId()} / {@code getPassword()}。</p>
 *
 * @author cyx
 */
public final class SecurityUtil {

    private SecurityUtil() {
    }

    /**
     * 从上下文获取登录用户
     *
     * @param <T> 业务模块的登录用户类型，须实现 {@link SecurityUser}
     * @return 登录用户，未登录返回 null
     */
    @SuppressWarnings("unchecked")
    public static <T extends SecurityUser> T getUserInfo() {
        return (T) Optional.of(SecurityContextHolder.getContext())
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
