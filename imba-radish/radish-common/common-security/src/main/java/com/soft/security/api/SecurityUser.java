package com.soft.security.api;

import org.springframework.security.core.userdetails.UserDetails;

/**
 * 安全上下文中的登录用户契约。
 *
 * <p>公共内核只认这个接口，不依赖任何业务模块的用户模型。业务模块实现
 * {@link PrincipalResolver}（以及登录认证使用的 {@code UserDetailsService}）时，
 * 返回的实现类应同时实现本接口，以便网关身份头中的用户 ID 能与用户主键核对。</p>
 *
 * @author cyx
 */
public interface SecurityUser extends UserDetails {

    /**
     * 用户主键（后端内部使用 Long，返回前端时由 VO 转 String，避免精度丢失）
     *
     * @return 用户 ID
     */
    Long getId();

    /**
     * 用户展示名（昵称优先；未实现时回退登录名），供跨模块服务构建通知/日志文案使用。
     *
     * @return 展示名
     */
    default String getNickname() {
        return getUsername();
    }
}
