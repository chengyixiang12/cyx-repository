package com.soft.gateway.auth;

import com.soft.common.utils.TokenIdentityUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

/**
 * 基于共享 Redis 的网关身份解析（响应式适配）。
 *
 * <p>解析链路与单体 {@code AuthorizationVerifyFilter} 等价，但刻意不调用
 * {@code UserDetailsService.loadUserByUsername}：从 {@code radish:token:<token>} 这个 JSON 字符串
 * 一次读出 {@code username} 与 {@code userId}
 * （登录/刷新时与 token 同 TTL 写入，登出/强制下线时删除，读写统一走 {@link TokenIdentityUtil}）。
 * 共享主体缓存由 system 在登录成功后写入，会因用户/角色变更失效且带兜底 TTL，
 * 因此**不能**作为网关鉴权的数据来源（缓存缺失时握有有效 token 的用户也会被 401）。
 * 此处只读 token 身份键，网关 classpath 无需任何业务类。</p>
 *
 * <p>当前用同步 {@link StringRedisTemplate} 读取，
 * 通过 {@link Schedulers#boundedElastic()} 隔离，避免阻塞 Netty event loop。
 * 后续可无感替换为 {@code ReactiveStringRedisTemplate} 或远程校验实现。</p>
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RedisGatewayIdentityResolver implements GatewayIdentityResolver {

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public Mono<GatewayIdentity> resolve(String token) {
        return Mono.<GatewayIdentity>fromCallable(() -> doResolve(token))
                .subscribeOn(Schedulers.boundedElastic())
                .onErrorResume(e -> {
                    log.error("网关身份解析失败: {}", e.getMessage());
                    return Mono.empty();
                });
    }

    private GatewayIdentity doResolve(String token) {
        TokenIdentityUtil.TokenIdentity identity = TokenIdentityUtil.read(stringRedisTemplate, token);
        if (identity == null || identity.username() == null || identity.username().isBlank()) {
            log.info("token 无效或已过期");
            return null;
        }
        String username = identity.username();
        String userIdText = identity.userId();
        if (userIdText == null || userIdText.isBlank()) {
            log.warn("用户 {} 的 token 身份信息缺失，拒绝放行", username);
            return null;
        }
        Long userId;
        try {
            userId = Long.valueOf(userIdText);
        } catch (NumberFormatException e) {
            log.warn("token 用户 ID 非法: {}", userIdText);
            return null;
        }
        return new GatewayIdentity(userId, username, token);
    }
}
