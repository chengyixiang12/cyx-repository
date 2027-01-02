package com.soft.security.api;

import com.alibaba.fastjson2.annotation.JSONField;
import lombok.Data;
import lombok.ToString;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.util.StringUtils;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 共享缓存中的用户安全主体数据（替代原 system 的 {@code UserDTO}，同时作为登录认证与请求上下文主体）。
 *
 * <p>字段与原 {@code UserDTO} 对齐：id / username / nickname / deptId / phone / email /
 * roleCodes / 启用与账号状态标志 / password（仅登录认证阶段使用，<b>不进入缓存</b>）。
 * 用户库所属服务在登录成功后写入 Redis（按 username 索引），各业务服务读取后直接作为
 * {@link SecurityUser} 放入安全上下文，无需依赖业务用户模型。</p>
 *
 * <p>序列化约束：{@link #password} 与派生的 {@link #getAuthorities()} 不参与 JSON 序列化，
 * 缓存中不含密码散列；缓存读取后的对象 {@code getPassword()} 为 {@code null}，
 * 仅供 {@code GatewayIdentityAuthenticationFilter} 装配上下文与 {@code @PreAuthorize} 使用。</p>
 *
 * @author cyx
 */
@Data
public class PrincipalData implements SecurityUser, CredentialsContainer, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private String username;

    private String nickname;

    private Long deptId;

    private String phone;

    private String email;

    /**
     * 密码散列：仅登录认证阶段（DaoAuthenticationProvider）使用，不写入共享缓存
     */
    @ToString.Exclude
    @JSONField(serialize = false)
    private String password;

    private List<String> roleCodes = new ArrayList<>();

    private boolean enabled = true;

    private boolean accountNonExpired = true;

    private boolean credentialsNonExpired = true;

    private boolean accountNonLocked = true;

    /**
     * 由角色编码派生权限集合（与 {@code roleCodes} 同源，不参与 JSON 序列化/反序列化）
     */
    @Override
    @JSONField(serialize = false)
    public Collection<? extends GrantedAuthority> getAuthorities() {
        if (roleCodes == null) {
            return List.of();
        }
        return roleCodes.stream()
                .filter(StringUtils::hasText)
                .map(SimpleGrantedAuthority::new)
                .toList();
    }

    /**
     * 认证完成后擦除凭证（Spring Security {@link CredentialsContainer} 约定）
     */
    @Override
    public void eraseCredentials() {
        this.password = null;
    }

    /**
     * 构建可写入共享缓存的副本：保留全部主体字段，剔除密码
     */
    public PrincipalData toCacheCopy() {
        PrincipalData copy = new PrincipalData();
        copy.setId(id);
        copy.setUsername(username);
        copy.setNickname(nickname);
        copy.setDeptId(deptId);
        copy.setPhone(phone);
        copy.setEmail(email);
        copy.setRoleCodes(roleCodes == null ? new ArrayList<>() : new ArrayList<>(roleCodes));
        copy.setEnabled(enabled);
        copy.setAccountNonExpired(accountNonExpired);
        copy.setCredentialsNonExpired(credentialsNonExpired);
        copy.setAccountNonLocked(accountNonLocked);
        return copy;
    }
}
