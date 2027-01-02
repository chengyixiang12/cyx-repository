package com.soft.sys.core.security;

import com.soft.sys.internal.PermissionInternalApi;
import com.soft.sys.service.SysPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限数据内部只读端点，实现 {@link PermissionInternalApi} 供其它业务服务复用。
 *
 * <p>直接查 system 的权限表，不经过 {@code @PreAuthorize} 判定；仅部署内网、
 * 不经网关对外暴露，调用方须在可信网络内。</p>
 *
 * @author cyx
 */
@RestController
@RequestMapping("/internal/permission")
@RequiredArgsConstructor
public class InternalPermissionController implements PermissionInternalApi {

    private final SysPermissionService sysPermissionService;

    @Override
    @PostMapping("/existEnableCode")
    public boolean existEnableCode(@RequestBody List<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return false;
        }
        return sysPermissionService.existEnableCode(codes.toArray(String[]::new));
    }

    @Override
    @PostMapping("/permissionsByRoleCodes")
    public List<String> getPermissionsByRoleCodes(@RequestBody List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return List.of();
        }
        return sysPermissionService.getPermissionsByRoleCodes(roleCodes);
    }
}
