package com.soft.module.security;

import com.soft.security.api.PermissionProvider;
import com.soft.sys.internal.PermissionInternalApi;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.Arrays;
import java.util.List;

/**
 * 通过 system 内部只读端点实时复用权限码数据，供 business 的 {@code @PreAuthorize} 判定。
 *
 * <p>业务模块无需权限表、也无需维护权限缓存副本。system 不可用时采取 fail-closed：
 * {@link #existEnableCode} 返回 true 以进入角色权限查询，而
 * {@link #getPermissionsByRoleCodes} 返回空集合，最终拒绝访问，避免误放行。</p>
 *
 * @author cyx
 */
@Slf4j
@RequiredArgsConstructor
public class RemotePermissionProvider implements PermissionProvider {

    private final PermissionInternalApi permissionInternalApi;

    @Override
    public boolean existEnableCode(String[] permissions) {
        if (permissions == null || permissions.length == 0) {
            return false;
        }
        try {
            return permissionInternalApi.existEnableCode(Arrays.asList(permissions));
        } catch (Exception e) {
            log.error("查询启用权限码失败，按 fail-closed 处理: permissions={}", Arrays.toString(permissions), e);
            return true;
        }
    }

    @Override
    public List<String> getPermissionsByRoleCodes(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return List.of();
        }
        try {
            List<String> permissions = permissionInternalApi.getPermissionsByRoleCodes(roleCodes);
            return permissions == null ? List.of() : permissions;
        } catch (Exception e) {
            log.error("查询角色权限码失败，按 fail-closed 处理: roleCodes={}", roleCodes, e);
            return List.of();
        }
    }
}
