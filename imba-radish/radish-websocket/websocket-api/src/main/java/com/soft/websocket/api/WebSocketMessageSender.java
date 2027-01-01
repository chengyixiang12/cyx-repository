package com.soft.websocket.api;

/**
 * 下行消息门面。
 *
 * <p>业务侧只依赖本接口下发指令，不接触 WebSocketSession / WebSocketSessionManager。
 * 实现由使用方提供：连接服务侧用本地实现直发内存会话，业务服务侧用远程门面投递到
 * 连接服务的 {@code /internal/ws/**}；两者共用本契约，内核只保留接口。</p>
 *
 * @author cyx
 */
public interface WebSocketMessageSender {

    /**
     * 向当前连接下发文本消息
     */
    void send(WsContext context, String payload);

    /**
     * 向指定用户的指定设备下发
     */
    void sendToDevice(Long userId, String deviceType, String payload);

    /**
     * 向指定用户的所有在线设备下发
     */
    void sendToUser(Long userId, String payload);
}
