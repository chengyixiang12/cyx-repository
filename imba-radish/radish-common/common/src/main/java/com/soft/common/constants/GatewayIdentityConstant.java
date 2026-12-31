package com.soft.common.constants;

/**
 * 网关向业务服务透传身份的请求头常量。
 *
 * <p>认证由网关统一完成，业务服务只信任网关写入的这两个请求头，
 * 客户端自带的同名头会被网关剥离。</p>
 *
 * @author cyx
 */
public final class GatewayIdentityConstant {

    private GatewayIdentityConstant() {
    }

    /**
     * 下游用户 ID（字符串形式，避免前端 Long 精度丢失）
     */
    public static final String HEADER_USER_ID = "X-User-Id";

    /**
     * 下游用户名
     */
    public static final String HEADER_USER_NAME = "X-User-Name";
}
