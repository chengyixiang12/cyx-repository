package com.soft.websocket.constant;

/**
 * WebSocket 内核使用的框架级指令名。
 *
 * <p>只放内核自身必须识别的指令（心跳、强制下线），业务指令由各业务模块自行定义并
 * 通过 {@code WebSocketConcreteHandler#getOrder()} 注册，内核不内置任何业务指令名。</p>
 *
 * @author cyx
 */
public final class WebSocketOrders {

    /** 心跳发起（服务端 -> 客户端） */
    public static final String PING = "PING";

    /** 心跳回复（客户端 -> 服务端） */
    public static final String PONG = "PONG";

    /** 强制下线（仅服务端下发，客户端上行会被拒绝） */
    public static final String FORCE_OFFLINE = "FORCE_OFFLINE";

    private WebSocketOrders() {
    }
}
