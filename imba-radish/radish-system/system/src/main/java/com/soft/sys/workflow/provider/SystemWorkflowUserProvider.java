package com.soft.sys.workflow.provider;

import com.soft.sys.entity.SysDept;
import com.soft.sys.entity.SysRole;
import com.soft.sys.entity.SysUser;
import com.soft.sys.entity.SysUserRole;
import com.soft.sys.service.SysDeptService;
import com.soft.sys.service.SysRoleService;
import com.soft.sys.service.SysUserRoleService;
import com.soft.sys.service.SysUsersService;
import com.soft.workflow.spi.WorkflowUserInfo;
import com.soft.workflow.spi.WorkflowUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * system 对工作流用户/组织 SPI 的实现：基于 sys_user / sys_role / sys_user_role / sys_dept。
 *
 * <p>radish-workflow 通过 {@link WorkflowUserProvider} 获取用户展示名、启用的用户/角色用户、
 * 部门负责人等数据，工作流模块本身不直接依赖 system 的用户实体与 Service。</p>
 *
 * @author cyx
 */
@Component
@RequiredArgsConstructor
public class SystemWorkflowUserProvider implements WorkflowUserProvider {

    private final SysUsersService sysUsersService;

    private final SysRoleService sysRoleService;

    private final SysUserRoleService sysUserRoleService;

    private final SysDeptService sysDeptService;

    @Override
    public Optional<WorkflowUserInfo> findUser(Long userId) {
        if (userId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(toInfo(sysUsersService.getById(userId)));
    }

    @Override
    public Map<Long, String> displayNames(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return new HashMap<>();
        }
        Map<Long, String> result = new HashMap<>();
        for (SysUser user : sysUsersService.listByIds(userIds)) {
            result.put(user.getId(), displayName(user));
        }
        return result;
    }

    @Override
    public List<WorkflowUserInfo> listEnabledUsers() {
        return sysUsersService.lambdaQuery()
                .eq(SysUser::getEnabled, true)
                .list()
                .stream()
                .map(this::toInfo)
                .toList();
    }

    @Override
    public List<WorkflowUserInfo> listEnabledUsersByRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return Collections.emptyList();
        }
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getCode, roleCode).one();
        if (role == null || role.getId() == null) {
            return Collections.emptyList();
        }
        List<SysUserRole> relations = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getRoleId, role.getId()).list();
        List<WorkflowUserInfo> result = new ArrayList<>();
        for (SysUserRole relation : relations) {
            SysUser user = sysUsersService.getById(relation.getUserId());
            if (user != null && Boolean.TRUE.equals(user.getEnabled())) {
                result.add(toInfo(user));
            }
        }
        return result;
    }

    @Override
    public List<Long> listEnabledUserIdsByRoleCode(String roleCode) {
        return listEnabledUsersByRoleCode(roleCode).stream()
                .map(WorkflowUserInfo::id)
                .toList();
    }

    @Override
    public Long deptLeaderOf(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = sysUsersService.getById(userId);
        if (user == null || user.getDeptId() == null) {
            return null;
        }
        Long deptId = user.getDeptId();
        Set<Long> visited = new HashSet<>();
        while (deptId != null && visited.add(deptId)) {
            SysDept dept = sysDeptService.getById(deptId);
            if (dept == null) {
                return null;
            }
            if (dept.getLeaderId() != null) {
                return dept.getLeaderId();
            }
            deptId = dept.getParentId();
        }
        return null;
    }

    private WorkflowUserInfo toInfo(SysUser user) {
        if (user == null) {
            return null;
        }
        return new WorkflowUserInfo(user.getId(), user.getUsername(), user.getNickname(),
                user.getEmail(), Boolean.TRUE.equals(user.getEnabled()));
    }

    private String displayName(SysUser user) {
        String nickname = user.getNickname();
        return nickname != null && !nickname.isBlank() ? nickname : user.getUsername();
    }
}
