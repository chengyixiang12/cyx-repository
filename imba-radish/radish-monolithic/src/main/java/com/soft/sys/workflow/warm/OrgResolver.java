package com.soft.sys.workflow.warm;

import com.soft.sys.entity.SysDept;
import com.soft.sys.entity.SysUser;
import com.soft.sys.service.SysDeptService;
import com.soft.sys.service.SysUsersService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Set;

/**
 * 轻量组织解析器：把「部门 → 负责人」这一层关系提供给流程引擎。
 *
 * <p>当前组织模型只有 sys_dept 树 + sys_user.dept_id（单部门），
 * V9 增补了 sys_dept.leader_id。本类不引入岗位表与汇报线表，保持最小增量；
 * 本部门未配置负责人时沿 parent_id 向上查找，并用 visited 防止脏数据形成环。</p>
 */
@Component
@RequiredArgsConstructor
public class OrgResolver {

    private final SysUsersService sysUsersService;

    private final SysDeptService sysDeptService;

    /**
     * 解析用户所在部门（含上级部门）的负责人
     *
     * @param userId 用户id
     * @return 负责人用户id；未配置返回 null
     */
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
}
