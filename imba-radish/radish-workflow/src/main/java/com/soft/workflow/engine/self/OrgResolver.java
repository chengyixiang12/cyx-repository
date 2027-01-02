package com.soft.workflow.engine.self;

import com.soft.workflow.spi.WorkflowUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 轻量组织解析器：把「部门 → 负责人」这一层关系提供给流程引擎。
 *
 * <p>当前组织模型只有 sys_dept 树 + sys_user.dept_id（单部门），
 * 具体遍历逻辑由宿主的 {@link WorkflowUserProvider#deptLeaderOf(Long)} 实现
 * （system 中基于 {@code sys_dept.leader_id} 与 {@code parent_id} 向上查找）。</p>
 */
@Component
@RequiredArgsConstructor
public class OrgResolver {

    private final WorkflowUserProvider workflowUserProvider;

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
        return workflowUserProvider.deptLeaderOf(userId);
    }
}
