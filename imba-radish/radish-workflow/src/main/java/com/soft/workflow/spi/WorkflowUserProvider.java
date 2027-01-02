package com.soft.workflow.spi;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 工作流与用户/组织域的契约（依赖倒置 SPI）。
 *
 * <p>工作流模块不直接依赖 system 的用户/角色/部门服务，由宿主的 system 服务提供实现
 * （{@code SystemWorkflowUserProvider}）；后续工作流独立部署时替换实现为远程调用即可。</p>
 *
 * @author cyx
 */
public interface WorkflowUserProvider {

    /**
     * 按主键查用户（不过滤启用状态，供办理人表达式校验与转办目标校验使用）
     */
    Optional<WorkflowUserInfo> findUser(Long userId);

    /**
     * 批量解析用户展示名（昵称优先，空则登录名）
     */
    Map<Long, String> displayNames(Collection<Long> userIds);

    /**
     * 全部启用用户（审批人下拉选项）
     */
    List<WorkflowUserInfo> listEnabledUsers();

    /**
     * 指定角色编码下的启用用户（角色用户下拉选项 / 页面展示）
     */
    List<WorkflowUserInfo> listEnabledUsersByRoleCode(String roleCode);

    /**
     * 指定角色编码下的启用用户 ID（办理人解析 role:{code}）
     */
    List<Long> listEnabledUserIdsByRoleCode(String roleCode);

    /**
     * 用户所属部门（含上级部门）的负责人 ID；未配置返回 null
     */
    Long deptLeaderOf(Long userId);
}
