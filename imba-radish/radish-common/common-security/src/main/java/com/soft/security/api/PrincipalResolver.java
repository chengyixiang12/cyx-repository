package com.soft.security.api;

/**
 * 登录主体解析 SPI：依据网关注入的 {@code X-User-Id} / {@code X-User-Name} 装配安全上下文。
 *
 * <p>适用于不持有用户库、从共享缓存（如 Redis）读取用户明细与角色的业务模块；
 * 入参携带不可变的 userId 与 username（Redis 实现按 username 定位缓存、校验 userId 一致），请求鉴权不再走 {@code UserDetailsService#loadUserByUsername(String)}，
 * 后者专注登录认证与主体缓存冷重建。注册本 SPI 是业务服务通过网关鉴权的必要条件，
 * 未注册时 {@code GatewayIdentityAuthenticationFilter} 直接拒绝放行（401）。</p>
 *
 * @author cyx
 */
public interface PrincipalResolver {

    /**
     * 解析登录主体
     *
     * @param userId   网关注入的用户 ID（不可变主键）
     * @param username 网关注入的登录名
     * @return 登录主体；返回 {@code null} 表示用户不存在或身份无效，过滤器将拒绝请求（401）
     */
    SecurityUser resolve(Long userId, String username);
}
