package com.soft.websocket.properties;

import com.soft.websocket.enums.WebSocketModule;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
     * 允许上行的业务指令白名单；命中后由 WebSocketBusinessForwarder 按
     * {@code WebSocketOrderEnum} 的归属模块转发给业务服务处理。
     * 内核框架指令（PING/PONG）与仅服务端下发的指令（FORCE_OFFLINE 等）不在此列。
     */
    private List<String> businessOrders = List.of();

    /**
     * 业务模块 -> 实际服务名覆盖（key 为 {@link WebSocketModule} 枚举名，如 SYSTEM / BUSINESS）。
     * 未配置时使用枚举的默认服务名。
     */
    private Map<String, String> moduleServices = new HashMap<>();

    public boolean isBusinessOrder(String order) {
        return order != null && businessOrders != null && businessOrders.contains(order);
    }

    /**
     * 解析业务模块对应的目标服务名（Nacos 覆盖优先，key 大小写不敏感；否则取枚举默认值）
     */
    public String resolveServiceName(WebSocketModule module) {
        if (module == null) {
            return null;
        }
        if (moduleServices != null) {
            String configured = moduleServices.get(module.name());
            if (configured == null) {
                configured = moduleServices.entrySet().stream()
                        .filter(entry -> entry.getKey() != null && entry.getKey().equalsIgnoreCase(module.name()))
                        .map(Map.Entry::getValue)
                        .findFirst()
                        .orElse(null);
            }
            if (configured != null && !configured.isBlank()) {
                return configured;
            }
        }
        return module.getDefaultServiceName();
    }

}
