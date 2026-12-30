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
}
