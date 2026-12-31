package com.soft.sys.core.security;

import com.soft.security.api.PermissionProvider;
import com.soft.sys.service.SysPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * system 服务对 {@link PermissionProvider} 的实现：权限数据来自 sys_permission 表。
 *
 * <p>其它业务模块可提供自己的实现；不提供时 common-security 使用默认实现（权限判定放行）。</p>
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class SystemPermissionProvider implements PermissionProvider {

    private final SysPermissionService sysPermissionService;

    @Override
    public boolean existEnableCode(String[] permissions) {
        return sysPermissionService.existEnableCode(permissions);
    }

    @Override
    public List<String> getPermissionsByRoleCodes(List<String> roleCodes) {
        return sysPermissionService.getPermissionsByRoleCodes(roleCodes);
    }
}
