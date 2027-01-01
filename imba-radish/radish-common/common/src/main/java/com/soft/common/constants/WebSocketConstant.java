package com.soft.common.constants;

/**
 * @auther cyx
 *  
 * @date 2024/11/21 23:03
 **/
public final class WebSocketConstant {

    /**
     * 用于存储在websocket中的用户信息
     */
    public final static String WEBSOCKET_USER = "ws_user";

    /**
     * websocket鉴权
     */
    public final static String AUTHORIZATION = "Authorization";

    /**
     * 设备类型（web / app / mini-program），握手参数与 session attributes 共用
     */
    public final static String DEVICE_TYPE = "deviceType";

    /**
     * 握手时写入的用户 ID（Long），供 WsContext 读取，避免内核依赖业务 UserDTO
     */
    public final static String WS_USER_ID = "ws_user_id";

    /**
     * PING 状态占位标记的 TTL（秒），过期未清除视为客户端失联
     */
    public final static int PING_STATUS_TTL_SECONDS = 40;

    /**
     * allowed-origins 未配置时的兜底来源（配置中心不可达时避免启动 NPE）
     */
    public final static String DEFAULT_ALLOWED_ORIGIN = "*";

}
