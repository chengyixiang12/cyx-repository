package com.soft.sys.utils;

import com.soft.common.constants.BaseConstant;
import com.soft.sys.model.dto.UserDTO;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

/**
 * @Author: cyx
 * @Description: 
 * @DateTime: 2024/10/25 16:37
 **/

public class SecurityUtil {

    /**
     * 从上下文获取用户信息
     * @return
     */
    public static UserDTO getUserInfo() {
        return Optional.of(SecurityContextHolder.getContext())
                .map(SecurityContext::getAuthentication)
                .map(Authentication::getPrincipal)
                .filter(UserDTO.class::isInstance)
                .map(UserDTO.class::cast)
                .orElse(null);
    }

    /**
     * 从上下文获取用户角色编码
     * @return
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
     * @return
     */
    public static boolean isAdmin() {
        return getRoleCodes().contains(BaseConstant.Role.MANAGER_ROLE_CODE);
    }
}
