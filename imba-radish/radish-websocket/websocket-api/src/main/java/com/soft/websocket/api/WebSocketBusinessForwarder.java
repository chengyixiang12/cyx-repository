package com.soft.websocket.api;

/**
 * 上行业务指令转发 SPI。
 *
 * <p>连接服务只处理内核框架指令（心跳等），业务指令由本接口实现按
 * {@code WebSocketOrderEnum} 的归属模块转发到对应业务服务处理，
 * 避免连接服务反向依赖业务模块。未配置实现时业务指令一律拒绝。</p>
 *
 * @author cyx
 */
public interface WebSocketBusinessForwarder {

    /**
     * 转发命中的业务指令到归属业务服务。
     *
     * @param context 当前连接上下文（含 userId / deviceType / Authorization）
     * @param order   指令编码（对应 {@code WebSocketOrderEnum#getCode()}）
     * @param payload 客户端原始文本帧
     */
    void forward(WsContext context, String order, String payload);
}
