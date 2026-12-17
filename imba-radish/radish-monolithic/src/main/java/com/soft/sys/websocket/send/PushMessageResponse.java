package com.soft.sys.websocket.send;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  推送消息发送参数
 * @date 2024/11/23 23:09
 **/
@EqualsAndHashCode(callSuper = true)
@Data
public class PushMessageResponse extends AbstractWebSocketResponse {

    /**
     * 消息体
     */
    private String body;

}
