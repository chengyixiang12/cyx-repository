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
     * 登出路径
     */
    public static final String LOGOUT_URL = "/logout";

    /**
     * 鉴权白名单配置前缀（Nacos 下发 spring.security.permit.url）
     */
    public static final String PERMIT_PROPERTY_PREFIX = "spring.security.permit";

    /**
     * 权限判定 Bean 名，供 {@code @PreAuthorize("@cps.hasPermission('...')")} 使用
     */
    public static final String PERMISSION_SERVICE_BEAN_NAME = "cps";

    /**
     * 无业务 {@code UserDetailsService} 时，默认主体的密码占位值
     */
    public static final String GATEWAY_USER_PASSWORD_PLACEHOLDER = "";
}
