package com.soft.websocket.auth;

import com.soft.common.utils.TokenIdentityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

/**
 * 基于共享 Redis 的 WS 服务身份解析。
 *
 * <p>与网关 token 鉴权共用同一套 Redis 身份链路，但不依赖
 * {@code UserDetailsService} / 业务 {@code UserDTO}：从 {@code radish:token:<token>} 这个 JSON 字符串
 * 一次读出 {@code username} 与 {@code userId}（读写统一走 {@link TokenIdentityUtil}）。
 * 共享主体缓存会因用户/角色变更失效且带兜底 TTL，不能作为身份来源，
 * 否则缓存缺失时 WS 握手也会失败。此处只读 token 身份键，
 * 因此本服务 classpath 无需任何业务类。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisWsIdentityResolver implements WsIdentityResolver {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public WsIdentity resolve(String token) {
        TokenIdentityUtil.TokenIdentity identity = TokenIdentityUtil.read(stringRedisTemplate, token);
        if (identity == null || identity.username() == null || identity.username().isBlank()) {
            log.info("token 无效或已过期");
            return null;
        }
        String username = identity.username();
        String userIdText = identity.userId();
        if (userIdText == null || userIdText.isBlank()) {
            log.warn("用户 {} 的 token 身份信息缺失，拒绝握手", username);
            return null;
        }
        Long userId;
        try {
            userId = Long.valueOf(userIdText);
        } catch (NumberFormatException e) {
            log.warn("token 用户 ID 非法: {}", userIdText);
            return null;
        }
        return new WsIdentity(userId, username, token);
    }
}
