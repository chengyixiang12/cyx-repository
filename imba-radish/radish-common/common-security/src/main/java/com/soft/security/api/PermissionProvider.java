package com.soft.security.api;

import java.util.List;

/**
 * 权限数据 SPI：由业务模块提供权限码的启用状态与角色权限码集合。
 *
 * <p>公共内核不查库、不感知权限表；未注册实现时使用
 * {@code DefaultPermissionProvider}（视为未配置权限数据，{@code @PreAuthorize} 放行）。</p>
 *
 * @author cyx
 */
public interface PermissionProvider {

    /**
     * 给定的权限码中是否存在「已启用且已登记」的权限
     *
     * @param permissions 权限码
     * @return true 表示需要做权限判定
     */
    boolean existEnableCode(String[] permissions);

    /**
     * 按角色编码查询其拥有的权限码
     *
     * @param roleCodes 当前登录人的角色编码
     * @return 权限码集合
     */
    List<String> getPermissionsByRoleCodes(List<String> roleCodes);
}
