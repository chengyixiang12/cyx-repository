package com.soft.websocket.api;

/**
 * 业务侧上行指令处理器 SPI，由各业务服务实现并注册为 Spring Bean。
 *
 * <p>与 {@link WebSocketConcreteHandler}（连接服务本地执行、可访问 session）不同，
 * 本接口面向业务服务，只拿到身份与下行能力，不接触 WebSocketSession。</p>
 *
 * @author cyx
 */
public interface WsUpstreamHandler<T> {

    String getOrder();

    void handle(WsUpstreamContext context, T message) throws Exception;
}
