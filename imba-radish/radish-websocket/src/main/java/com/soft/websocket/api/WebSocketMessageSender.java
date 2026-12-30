package com.soft.websocket.api;

/**
 * 下行消息门面。
 *
 * <p>业务侧只依赖本接口下发指令，不接触 WebSocketSession / WebSocketSessionManager。
 * 单体阶段由本地实现直发；微服务阶段可替换为 Redis Pub/Sub 等远程投递实现。</p>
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
