package com.soft.websocket.receive;

import lombok.Data;

/**
 * @auther cyx
 *  指令接收参数
 * @date 2024/11/23 21:34
 **/
@Data
public abstract class AbstractWebSocketRequest {

    /**
     * 指令
     */
    private String order;

    /**
     * 消息
     */
    private String msg;
}
