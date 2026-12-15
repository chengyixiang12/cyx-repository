package com.soft.sys.websocket.receive;

import com.alibaba.fastjson2.JSONArray;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  推送消息接收参数
 * @date 2024/11/23 23:06
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class PushMessageRequest extends AbstractWebSocketRequest {

    /**
     * 消息
     */
    private String message;

    /**
     * 接收者
     */
    private JSONArray receivers;
}
