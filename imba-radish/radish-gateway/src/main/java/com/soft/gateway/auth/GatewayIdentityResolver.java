package com.soft.gateway.auth;

import reactor.core.publisher.Mono;

/**
 * 网关身份解析 SPI（响应式）。
 *
 * <p>网关不查数据库、不加载业务 UserDTO：默认实现从共享 Redis 读取
 * {@code radish:token:<token>} 与 {@code radish:users::<username>} 完成解析。
 * 后续若改为调用 system 服务的 HTTP 接口或校验签名 token，替换本实现即可，
 * 鉴权过滤器无需改动。</p>
 *
 * @author cyx
 */
public interface GatewayIdentityResolver {

    /**
     * @return 解析成功返回身份；token 无效/过期、用户缓存缺失或解析异常时返回 {@link Mono#empty()}
     */
    Mono<GatewayIdentity> resolve(String token);
}
