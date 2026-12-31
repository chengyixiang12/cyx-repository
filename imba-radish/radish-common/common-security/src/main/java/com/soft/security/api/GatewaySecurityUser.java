package com.soft.security.api;

import com.soft.security.constant.SecurityConstant;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * 依据网关身份头构造的轻量登录主体。
 *
 * <p>适用于不查用户库、只需建立安全上下文的业务模块；也用于业务模块的
 * {@code UserDetailsService} 返回值未实现 {@link SecurityUser} 的兜底场景。</p>
 *
 * @author cyx
 */
public class GatewaySecurityUser extends User implements SecurityUser {

    private final Long id;

    public GatewaySecurityUser(Long id, String username, Collection<? extends GrantedAuthority> authorities) {
        super(username, SecurityConstant.GATEWAY_USER_PASSWORD_PLACEHOLDER, authorities);
        this.id = id;
    }

    @Override
    public Long getId() {
        return id;
    }
}
