package com.soft.workflow.spi;

/**
 * 工作流所需的最小用户视图，由业务服务通过 {@link WorkflowUserProvider} 提供。
 *
 * @param id       用户主键
 * @param username 登录名
 * @param nickname 昵称（可为空）
 * @param email    邮箱（可为空）
 * @param enabled  是否启用
 * @author cyx
 */
public record WorkflowUserInfo(Long id, String username, String nickname, String email, boolean enabled) {

    /**
     * 展示名：优先昵称，为空时回退登录名
     */
    public String displayName() {
        return nickname != null && !nickname.isBlank() ? nickname : username;
    }
}
