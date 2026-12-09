package com.soft.sys.workflow.self;

import com.soft.sys.entity.SysRole;
import com.soft.sys.entity.SysUser;
import com.soft.sys.entity.SysUserRole;
import com.soft.sys.entity.WfInstance;
import com.soft.sys.service.SysRoleService;
import com.soft.sys.service.SysUserRoleService;
import com.soft.sys.service.SysUsersService;
import com.soft.sys.workflow.self.model.FlowNode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * 自研引擎办理人解析器。
 *
 * <p>节点 config.assignee 支持四种表达式，与设计器办理人选择组件一一对应：
 * <ul>
 *   <li>{@code user:{id}} —— 指定用户</li>
 *   <li>{@code role:{code}} —— 角色下全部启用用户</li>
 *   <li>{@code deptLeader} —— 发起人部门负责人</li>
 *   <li>{@code initiator} —— 发起人本人</li>
 * </ul>
 * 空表达式或解析不到（角色下无启用用户等）时返回空列表，由引擎报错拦截或门面层兜底。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AssigneeResolver {

    public static final String USER_PREFIX = "user:";
    public static final String ROLE_PREFIX = "role:";

    private final SysUsersService sysUsersService;
    private final SysRoleService sysRoleService;
    private final SysUserRoleService sysUserRoleService;
    private final OrgResolver orgResolver;

    /**
     * 解析节点办理人；返回空列表表示需回退到审批人序列。
     */
    public List<Long> resolve(FlowNode node, WfInstance instance) {
        Map<String, Object> config = node.getConfig();
        if (config == null) {
            return Collections.emptyList();
        }
        Object raw = config.get("assignee");
        if (raw == null || String.valueOf(raw).isBlank()) {
            return Collections.emptyList();
        }
        String expr = String.valueOf(raw).trim();

        if (expr.startsWith(USER_PREFIX)) {
            return parseUser(expr.substring(USER_PREFIX.length()));
        }
        if (expr.startsWith(ROLE_PREFIX)) {
            return usersOfRole(expr.substring(ROLE_PREFIX.length()));
        }
        return switch (expr) {
            case "deptLeader" -> single(orgResolver.deptLeaderOf(instance.getCreateBy()));
            case "initiator" -> single(instance.getCreateBy());
            default -> Collections.emptyList();
        };
    }

    private List<Long> parseUser(String id) {
        try {
            Long userId = Long.valueOf(id.trim());
            return sysUsersService.getById(userId) == null ? Collections.emptyList() : List.of(userId);
        } catch (NumberFormatException e) {
            log.warn("非法用户办理人表达式：user:{}", id);
            return Collections.emptyList();
        }
    }

    private List<Long> usersOfRole(String code) {
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getCode, code).one();
        if (role == null || role.getId() == null) {
            log.warn("角色[{}]不存在，办理人解析为空", code);
            return Collections.emptyList();
        }
        List<SysUserRole> relations = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getRoleId, role.getId()).list();
        List<Long> result = new ArrayList<>();
        for (SysUserRole rel : relations) {
            SysUser user = sysUsersService.getById(rel.getUserId());
            if (user != null && Boolean.TRUE.equals(user.getEnabled())) {
                result.add(user.getId());
            }
        }
        return result;
    }

    private List<Long> single(Long id) {
        return id == null ? Collections.emptyList() : List.of(id);
    }
}
