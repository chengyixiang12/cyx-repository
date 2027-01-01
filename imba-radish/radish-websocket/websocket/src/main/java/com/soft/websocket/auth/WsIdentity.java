package com.soft.websocket.auth;

/**
 * 握手阶段解析出的用户身份。
 *
 * @param userId   用户 ID（写入 {@code WS_USER_ID} attribute，供内核登记会话）
 * @param username 用户名
 * @param token    原始 token（不含 Bearer 前缀）
 * @author cyx
 */
public record WsIdentity(Long userId, String username, String token) {
}
