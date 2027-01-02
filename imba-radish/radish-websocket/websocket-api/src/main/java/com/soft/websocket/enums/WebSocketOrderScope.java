package com.soft.websocket.enums;

/**
 * WebSocket 指令处理层级。
 *
 * @author cyx
 */
public enum WebSocketOrderScope {

    /**
     * 内核指令：由 radish-websocket 本地处理器直接处理（如心跳、强制下线）
     */
    KERNEL,

    /**
     * 业务指令：转发到归属业务服务，由业务侧 {@code WsUpstreamHandler} 处理
     */
    BUSINESS
}
