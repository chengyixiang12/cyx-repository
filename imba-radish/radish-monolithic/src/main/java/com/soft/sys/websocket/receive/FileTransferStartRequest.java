package com.soft.sys.websocket.receive;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  文件传输开始接收参数
 * @date 2024/12/30 15:37
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class FileTransferStartRequest extends AbstractWebSocketRequest {

    /**
     * 文件hash值
     */
    private String fileHash;
}
