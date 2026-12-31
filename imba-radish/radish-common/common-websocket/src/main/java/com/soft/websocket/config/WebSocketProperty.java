package com.soft.websocket.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 *
 * @author cyx
 * @date 2026-06-10
 */

@Component
@Data
@ConfigurationProperties(prefix = "websocket")
public class WebSocketProperty {

    /**
     * 源
     */
    private List<String> allowedOrigins;

    /**
     * 二进制帧路由到的指令，由使用方配置；内核不内置任何业务指令名。
     * 未配置时二进制帧会被忽略。
     */
    private String binaryOrder;

    /**
     * 允许上行的业务指令白名单；命中后由 WebSocketBusinessForwarder 转发给业务服务处理。
     * 内核框架指令（PING/PONG）与仅服务端下发的指令（FORCE_OFFLINE 等）不在此列。
     */
    private List<String> businessOrders = List.of();

    public boolean isBusinessOrder(String order) {
        return order != null && businessOrders != null && businessOrders.contains(order);
    }

    /**
     * 端点开关配置，见 WebSocketConfig 的 @ConditionalOnProperty
     */
    private Gateway gateway = new Gateway();

    @Data
    public static class Gateway {

        /**
         * 是否注册 /ws 端点；默认 true 兼容单体，业务服务引入本库时配 false
         */
        private boolean enabled = true;
    }
}
