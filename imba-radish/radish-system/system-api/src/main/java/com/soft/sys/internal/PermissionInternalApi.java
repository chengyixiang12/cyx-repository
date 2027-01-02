package com.soft.sys.internal;

import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.PostExchange;

import java.util.List;

/**
 * {@code radish-system} 的 {@code /internal/permission/**} 内部只读权限契约。
 *
 * <p>供其它业务服务通过 {@code com.soft.common.http.HttpServiceClientFactory} 生成声明式代理，
 * 实时复用 system 的权限码数据，无需各自建权限表或维护权限缓存副本。</p>
 *
 * <p>仅用于内网服务间调用，不经网关对外暴露。</p>
 *
 * @author cyx
 */
public interface PermissionInternalApi {

    /**
     * 这些权限码中是否存在「已启用且已登记」的权限
     */
    @PostExchange(value = "/existEnableCode", contentType = "application/json")
    boolean existEnableCode(@RequestBody List<String> codes);

    /**
     * 按角色编码查询其拥有的全部权限码
     */
    @PostExchange(value = "/permissionsByRoleCodes", contentType = "application/json")
    List<String> getPermissionsByRoleCodes(@RequestBody List<String> roleCodes);
}
