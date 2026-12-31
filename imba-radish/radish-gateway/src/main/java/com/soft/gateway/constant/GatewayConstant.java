package com.soft.gateway.constant;

/**
 * 网关常量。
 *
 * <p>网关把解析出的身份通过请求头传递给下游服务；下游只信任网关写入的值，
 * 客户端自带的同名请求头会被 {@code IdentityRequestWrapper} 覆盖。</p>
 *
 * @author cyx
 */
public final class GatewayConstant {

    private GatewayConstant() {
    }

    /**
     * 下游用户 ID（字符串形式，避免 header 精度问题）
     */
    public static final String HEADER_USER_ID = "X-User-Id";

    /**
     * 下游用户名
     */
    public static final String HEADER_USER_NAME = "X-User-Name";

    /**
     * 用户缓存 JSON 中用户 ID 字段名
     */
    public static final String USER_INFO_ID_FIELD = "id";

    /**
     * 反向代理写入的真实客户端 IP（Nginx 必须覆盖为 $remote_addr）
     */
    public static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";

    /**
     * 网关下发的研发标识，供后续路由/审计使用
     */
    public static final String GATEWAY_NAME = "radish-gateway";
}
