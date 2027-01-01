package com.soft.websocket.auth;

/**
 * WS 服务身份解析 SPI。
 *
 * <p>本服务不查数据库、不加载业务 {@code UserDTO}：默认实现从共享 Redis 读取
 * {@code radish:token:<token>} 与 {@code radish:users::<username>} 完成解析。
 * 后续若改为调用 system 服务的 HTTP 接口或校验签名 token，替换本实现即可，握手鉴权器无需改动。</p>
 *
 * @author cyx
 */
public interface WsIdentityResolver {

    /**
     * @return 解析成功返回身份，token 无效/过期或用户缓存缺失时返回 null
     */
    WsIdentity resolve(String token);
}
