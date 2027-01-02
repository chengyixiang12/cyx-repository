package com.soft.security.api;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.util.StringUtils;

import java.util.Collection;
import java.util.List;

/**
 * 由共享缓存 {@link PrincipalData} 装配的登录主体，不含密码。
 *
 * <p>供实现 {@code PrincipalResolver} 的业务模块直接返回，兼容
 * {@code SecurityUtil#getUserInfo()} 与 {@code @PreAuthorize}。</p>
 *
 * @author cyx
 */
public class CachedSecurityUser implements SecurityUser {

    private final PrincipalData data;

    public CachedSecurityUser(PrincipalData data) {
        this.data = data;
    }

    public Long getDeptId() {
        return data.getDeptId();
    }

    @Override
    public Long getId() {
        return data.getId();
    }

    @Override
    public String getUsername() {
        return data.getUsername();
    }

    @Override
    public String getNickname() {
        return StringUtils.hasText(data.getNickname()) ? data.getNickname() : getUsername();
    }

    @Override
    public String getPassword() {
        return "";
    }

    @Override
    public boolean isEnabled() {
        return data.isEnabled();
    }

    @Override
    public boolean isAccountNonExpired() {
        return data.isAccountNonExpired();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return data.isCredentialsNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return data.isAccountNonLocked();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<String> roleCodes = data.getRoleCodes();
        if (roleCodes == null) {
            return List.of();
        }
        return roleCodes.stream()
                .filter(StringUtils::hasText)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }
}
