package com.soft.security.permission;

import com.soft.security.api.PermissionProvider;
import com.soft.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.PatternMatchUtils;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 方法级权限判定，Bean 名 {@code cps}，供 {@code @PreAuthorize("@cps.hasPermission('...')")} 使用。
 *
 * <p>权限数据由业务模块通过 {@link PermissionProvider} SPI 注入，内核不查库。</p>
 *
 * @author cyx
 */
@Slf4j
@RequiredArgsConstructor
public class CustomPermissionService {

    private final PermissionProvider permissionProvider;

    /**
     * 是否拥有给定权限码之一
     *
     * @param permissions 权限码
     * @return true 放行
     */
    public boolean hasPermission(String... permissions) {
        if (permissions == null) {
            return false;
        }

        boolean enableCodeFlag = permissionProvider.existEnableCode(permissions);
        if (!enableCodeFlag) {
            log.debug("权限被禁用或不存在");
            return true;
        }

        List<String> roleCodes = SecurityUtil.getRoleCodes();
        if (roleCodes.isEmpty()) {
            return false;
        }

        List<String> permissionsData = permissionProvider.getPermissionsByRoleCodes(roleCodes);
        if (permissionsData == null) {
            return false;
        }

        return permissionsData.stream()
                .filter(StringUtils::hasText)
                .anyMatch(item -> PatternMatchUtils.simpleMatch(permissions, item));
    }
}
