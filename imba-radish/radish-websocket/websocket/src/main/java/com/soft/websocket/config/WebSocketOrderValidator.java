package com.soft.websocket.config;

import com.soft.websocket.enums.WebSocketModule;
import com.soft.websocket.enums.WebSocketOrderEnum;
import com.soft.websocket.properties.WebSocketProperty;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Map;

/**
 * WebSocket 指令配置启动校验：对比 {@link WebSocketOrderEnum}（唯一事实源）与
 * {@code websocket.business-orders} / {@code websocket.module-services} 配置，
 * 不一致时输出告警日志，避免指令静默不可达（不阻断启动）。
 *
 * @author cyx
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketOrderValidator {

    private final WebSocketProperty webSocketProperty;

    @PostConstruct
    public void validate() {
        // 1) 白名单中的指令必须在枚举中定义、属于业务指令且允许客户端上行
        if (webSocketProperty.getBusinessOrders() != null) {
            for (String order : webSocketProperty.getBusinessOrders()) {
                WebSocketOrderEnum orderEnum = WebSocketOrderEnum.fromCode(order).orElse(null);
                if (orderEnum == null) {
                    log.warn("websocket.business-orders 中的指令 {} 未在 WebSocketOrderEnum 定义", order);
                } else if (!orderEnum.isBusiness()) {
                    log.warn("websocket.business-orders 中的指令 {} 是内核指令，不会走业务转发", order);
                } else if (!orderEnum.isClientUpstream()) {
                    log.warn("websocket.business-orders 中的指令 {} 仅服务端下发，客户端上行仍会被拒绝", order);
                } else if (orderEnum.getModule() == null) {
                    log.warn("websocket.business-orders 中的指令 {} 未声明归属模块", order);
                }
            }
        }

        // 2) 枚举中允许客户端上行的业务指令若未加入白名单，提示当前不会转发
        for (WebSocketOrderEnum orderEnum : WebSocketOrderEnum.values()) {
            if (orderEnum.isBusiness() && orderEnum.isClientUpstream()
                    && !webSocketProperty.isBusinessOrder(orderEnum.getCode())) {
                log.warn("业务指令 {} 尚未加入 websocket.business-orders，当前不会转发到 {}",
                        orderEnum.getCode(), orderEnum.getModule());
            }
        }

        // 3) module-services 覆盖配置的 key 必须是合法的归属模块
        Map<String, String> moduleServices = webSocketProperty.getModuleServices();
        if (moduleServices != null) {
            for (String moduleKey : moduleServices.keySet()) {
                boolean valid = Arrays.stream(WebSocketModule.values())
                        .anyMatch(module -> module.name().equalsIgnoreCase(moduleKey));
                if (!valid) {
                    log.warn("websocket.module-services 中的模块 {} 未在 WebSocketModule 定义", moduleKey);
                }
            }
        }
    }
}
