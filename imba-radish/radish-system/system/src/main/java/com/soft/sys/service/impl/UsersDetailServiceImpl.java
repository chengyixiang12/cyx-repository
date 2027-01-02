package com.soft.sys.service.impl;

import com.soft.security.api.PrincipalData;
import com.soft.sys.entity.SysUser;
import com.soft.sys.mapper.SysUsersMapper;
import com.soft.sys.service.SysRoleService;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 登录认证用的用户明细加载器。
 *
 * <p>实时查库返回 {@link PrincipalData}（含密码散列，供 DaoAuthenticationProvider 校验），
 * 不加 Spring Cache：登录低频，实时查库可避免缓存中的旧密码、旧锁定状态；
 * 登录成功后由 {@code AuthServiceImpl} 调用 {@link com.soft.sys.core.security.UserPrincipalCache}
 * 写入剔除密码后的主体缓存供各业务服务鉴权使用。</p>
 *
 * @author cyq
 * @description 针对表【users】的数据库操作Service实现
 * @createDate 2024-09-30 15:49:52
 */
@Service
@Slf4j
public class UsersDetailServiceImpl implements UserDetailsService {

    private final SysUsersMapper sysUsersMapper;

    private final SysRoleService sysRoleService;

    public UsersDetailServiceImpl(SysUsersMapper sysUsersMapper, SysRoleService sysRoleService) {
        this.sysUsersMapper = sysUsersMapper;
        this.sysRoleService = sysRoleService;
    }

    @Override
    public @NonNull UserDetails loadUserByUsername(@NonNull String username) throws UsernameNotFoundException {
        SysUser sysUser = sysUsersMapper.loadUser(username);
        if (sysUser == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        // 角色集合
        List<String> roleCodes = sysRoleService.getRoleCodesByUserId(sysUser.getId());

        PrincipalData principal = new PrincipalData();
        principal.setId(sysUser.getId());
        principal.setUsername(sysUser.getUsername());
        principal.setDeptId(sysUser.getDeptId());
        principal.setPhone(sysUser.getPhone());
        principal.setNickname(sysUser.getNickname());
        principal.setEmail(sysUser.getEmail());
        principal.setPassword(sysUser.getPassword());
        principal.setRoleCodes(roleCodes);
        principal.setEnabled(sysUser.getEnabled());
        principal.setAccountNonExpired(sysUser.getAccountNonExpired());
        principal.setCredentialsNonExpired(sysUser.getCredentialsNonExpired());
        principal.setAccountNonLocked(sysUser.getAccountNonLocked());
        return principal;
    }
}
