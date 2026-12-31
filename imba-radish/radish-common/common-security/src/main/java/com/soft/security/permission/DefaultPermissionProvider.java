package com.soft.security.permission;

import com.soft.security.api.PermissionProvider;

import java.util.List;

/**
 * 默认权限数据提供者：未注册业务实现时视为「未配置权限数据」，权限判定放行。
 *
 * <p>语义与原 system 侧 {@code CustomPermissionService} 一致：权限码被禁用或不存在时放行。</p>
 *
 * @author cyx
 */
public class DefaultPermissionProvider implements PermissionProvider {

    @Override
    public boolean existEnableCode(String[] permissions) {
        return false;
    }

    @Override
    public List<String> getPermissionsByRoleCodes(List<String> roleCodes) {
        return List.of();
    }
}
