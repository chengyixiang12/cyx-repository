package com.soft.sys.websocket.api;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @auther cyx
 *  websocket具体逻辑统一管理
 * @date 2024/11/22 10:04
 **/

public class WebSocketConcreteHolder {

    private final static Map<String, WebSocketConcreteHandler<?>> CONCRETE_HANDLER_MAP = new ConcurrentHashMap<>();

    /**
     * 获取具体逻辑处理器
     * @param order
     * @return
     */
    public static WebSocketConcreteHandler<?> getConcreteHandler(String order) {
        return CONCRETE_HANDLER_MAP.get(order);
    }

    /**
     * 添加具体逻辑处理器
     * @param key
     * @param webSocketConcreteHandler
     */
    public static void addConcreteHandler(String key, WebSocketConcreteHandler<?> webSocketConcreteHandler) {
        CONCRETE_HANDLER_MAP.put(key, webSocketConcreteHandler);
    }
}
