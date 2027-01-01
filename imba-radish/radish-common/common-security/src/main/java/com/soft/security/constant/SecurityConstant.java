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
}
