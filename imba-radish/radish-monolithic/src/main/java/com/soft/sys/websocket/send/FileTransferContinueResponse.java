package com.soft.sys.websocket.send;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  文件传输断点续传发送消息参数
 * @date 2025/1/2 11:45
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class FileTransferContinueResponse extends AbstractWebSocketResponse {

    /**
     * 分片索引
     */
    private Integer index;
}
