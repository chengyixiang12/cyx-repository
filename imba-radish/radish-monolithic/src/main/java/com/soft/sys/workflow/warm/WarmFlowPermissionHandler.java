package com.soft.sys.workflow.warm;

import com.soft.sys.model.dto.UserDTO;
import org.dromara.warm.flow.core.handler.PermissionHandler;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * warm-flow 当前办理人与权限标识处理器。
 *
 * <p>由 {@code warm-flow.permission_handler_path} 通过类路径反射实例化，因此刻意不依赖
 * Spring 注入，直接读取 SecurityContextHolder。启动初始化、定时任务等无请求上下文的场景
 * 返回空值，避免引擎在这些时机因拿不到当前用户而失败。</p>
 *
 * <p>权限标识约定：用户为 {@code user:<id>}，角色为 {@code role:<code>}；
 * 流程定义节点的 permissionFlag 使用同样的格式即可匹配。</p>
 */
public class WarmFlowPermissionHandler implements PermissionHandler {

    public static final String USER_PREFIX = "user:";
    public static final String ROLE_PREFIX = "role:";

    @Override
    public List<String> permissions() {
        Authentication auth = currentAuth();
        if (auth == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        if (auth.getPrincipal() instanceof UserDTO user && user.getId() != null) {
            result.add(USER_PREFIX + user.getId());
        }
        for (GrantedAuthority authority : auth.getAuthorities()) {
            result.add(ROLE_PREFIX + authority.getAuthority());
        }
        return result;
    }

    @Override
    public String getHandler() {
        Authentication auth = currentAuth();
        if (auth != null && auth.getPrincipal() instanceof UserDTO user && user.getId() != null) {
            return String.valueOf(user.getId());
        }
        return null;
    }

    private Authentication currentAuth() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() instanceof String) {
            return null;
        }
        return auth;
    }
}
