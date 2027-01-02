package com.soft.security.constant;

/**
 * Spring Security 公共内核常量。
 *
 * @author cyx
 */
public final class SecurityConstant {

    private SecurityConstant() {
    }

    /**
     * 免鉴权路径标记的配置前缀（Nacos 下发 security.permit.url）
     */
    public static final String PERMIT_PROPERTY_PREFIX = "security.permit";

    /**
     * 权限判定 Bean 名，供 {@code @PreAuthorize("@cps.hasPermission('...')")} 使用
     */
    public static final String PERMISSION_SERVICE_BEAN_NAME = "cps";

    /**
     * 主体解析来源配置前缀（{@code security.principal.source}）
     */
    public static final String PRINCIPAL_SOURCE_PROPERTY_PREFIX = "security.principal";

    /**
     * 权限数据来源配置前缀（{@code security.permission.source}）
     */
    public static final String PERMISSION_SOURCE_PROPERTY_PREFIX = "security.permission";

    /**
     * 使用共享 Redis 作为数据源的配置值
     */
    public static final String SOURCE_REDIS = "redis";

    /**
     * 远程复用 system 权限数据的配置值
     */
    public static final String SOURCE_REMOTE = "remote";
}
