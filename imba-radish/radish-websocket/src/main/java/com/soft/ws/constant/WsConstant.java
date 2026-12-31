package com.soft.ws.constant;

/**
 * WebSocket 连接服务常量。
 *
 * @author cyx
 */
public final class WsConstant {

    private WsConstant() {
    }

    /**
     * 用户缓存 JSON 中用户 ID 字段名
     */
    public static final String USER_INFO_ID_FIELD = "id";

    /**
     * 业务指令转发失败时给客户端的提示
     */
    public static final String UPSTREAM_UNAVAILABLE_MSG = "业务服务暂不可用，请稍后再试";
}
