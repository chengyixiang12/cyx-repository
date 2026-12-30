package com.soft.websocket.api;

import org.springframework.web.socket.AbstractWebSocketMessage;

import java.io.IOException;

/**
 * WebSocket 具体指令处理器契约。
 *
 * <p>契约属于公共内核：业务模块实现本接口并声明为 Spring Bean，
 * 由 {@code WebSocketConcreteRegistry} 自动发现，无需修改内核代码。
 * 指令标识用字符串，业务侧可自定义，不依赖任何业务枚举。</p>
 *
 * @author cyx
 * @date 2024/11/22 0:14
 **/
public interface WebSocketConcreteHandler<T> {

    /**
     * 指令标识
     */
    String getOrder();

    /**
     * 处理一条上行消息
     *
     * @param context 连接上下文，屏蔽底层 WebSocketSession
     * @param message 上行帧
     */
    void handle(WsContext context, AbstractWebSocketMessage<T> message) throws IOException;
}
