package com.soft.websocket.enums;

import lombok.Getter;

/**
 * WebSocket 业务指令归属模块。
 *
 * <p>枚举只表达逻辑归属，默认服务名仅作兜底；实际服务名可在 Nacos
 * {@code radish-websocket.yml} 的 {@code websocket.module-services} 中按环境覆盖
 * （key 为枚举名，如 {@code SYSTEM}、{@code BUSINESS}）。</p>
 *
 * @author cyx
 */
@Getter
public enum WebSocketModule {

    /**
     * 系统业务服务
     */
    SYSTEM("radish-system"),

    /**
     * 业务扩展服务
     */
    BUSINESS("radish-business");

    private final String defaultServiceName;

    WebSocketModule(String defaultServiceName) {
        this.defaultServiceName = defaultServiceName;
    }
}
