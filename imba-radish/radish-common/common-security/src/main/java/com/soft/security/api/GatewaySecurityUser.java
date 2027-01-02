package com.soft.security.api;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * 依据网关身份头构造的轻量登录主体。
 *
 * <p>适用于不查用户库、只需建立安全上下文的业务模块，由模块自行实现
 * {@link PrincipalResolver} 返回，不参与默认兜底放行。</p>
 *
 * @author cyx
 */
public class GatewaySecurityUser extends User implements SecurityUser {

    private final Long id;

    public GatewaySecurityUser(Long id, String username, Collection<? extends GrantedAuthority> authorities) {
        super(username, "", authorities);
        this.id = id;
    }

    @Override
    public Long getId() {
        return id;
    }
}
