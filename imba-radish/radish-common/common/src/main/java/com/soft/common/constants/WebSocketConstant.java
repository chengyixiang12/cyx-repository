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

    /**
     * 唯一持有长连接的服务名（服务间 lb:// 调用与 Nacos 服务发现共用）
     */
    public final static String WS_SERVICE_NAME = "radish-websocket";

    /**
     * 承载业务逻辑的服务名（WS 连接服务把上行业务指令转发至此）
     */
    public final static String SYSTEM_SERVICE_NAME = "radish-system";

    /**
     * WS 服务内部接口基础路径，仅服务间调用，网关不对外暴露
     */
    public final static String INTERNAL_BASE_PATH = "/internal/ws";

    public final static String INTERNAL_PATH_SEND_TO_USER = "/sendToUser";
    public final static String INTERNAL_PATH_SEND_TO_DEVICE = "/sendToDevice";
    public final static String INTERNAL_PATH_KICK = "/kick";
    public final static String INTERNAL_PATH_ONLINE = "/online";
    public final static String INTERNAL_PATH_ONLINE_ANY = "/onlineAny";
    public final static String INTERNAL_PATH_CLOSE_DEVICE = "/closeDevice";
    public final static String INTERNAL_PATH_CLOSE_SESSIONS = "/closeSessions";
    public final static String INTERNAL_PATH_CLOSE_ALL = "/closeAll";
    public final static String INTERNAL_PATH_SESSION_KEYS = "/sessionKeys";
    public final static String INTERNAL_PATH_UPSTREAM = "/upstream";
    public final static String INTERNAL_PATH_UPDATE_TOKEN = "/updateToken";
}
