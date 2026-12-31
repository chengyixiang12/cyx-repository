package com.soft.websocket.api;

/**
 * 业务侧处理上行 WS 指令时的上下文，不持有 WebSocketSession。
 *
 * <p>由业务服务构造，下行通过 {@link WebSocketMessageSender#sendToDevice} 定向投递到
 * 发起请求的那条连接，适合连接服务与业务服务分进程部署的场景。</p>
 *
 * @author cyx
 */
public final class WsUpstreamContext {

    private final Long userId;
    private final String deviceType;
    private final String authorization;
    private final WebSocketMessageSender messageSender;

    public WsUpstreamContext(Long userId, String deviceType, String authorization,
                             WebSocketMessageSender messageSender) {
        this.userId = userId;
        this.deviceType = deviceType;
        this.authorization = authorization;
        this.messageSender = messageSender;
    }

    public Long userId() {
        return userId;
    }

    public String deviceType() {
        return deviceType;
    }

    public String authorization() {
        return authorization;
    }

    /**
     * 向当前发起上行的连接下发文本消息
     */
    public void send(String payload) {
        messageSender.sendToDevice(userId, deviceType, payload);
    }
}
