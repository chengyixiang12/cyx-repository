package com.soft.gateway.auth;

/**
 * 网关解析出的用户身份，用于向下游传递与 WebSocket 会话登记。
 *
 * @param userId   用户 ID（下游通过 {@code X-User-Id} 请求头获取）
 * @param username 用户名
 * @param token    原始 token（不含 Bearer 前缀）
 * @author cyx
 */
public record GatewayIdentity(Long userId, String username, String token) {
}
