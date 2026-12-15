package com.soft.sys.websocket.receive;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  文件传输结束接收参数
 * @date 2024/12/30 20:15
 **/

@EqualsAndHashCode(callSuper = true)
@Data
public class FileTransferOverRequest extends AbstractWebSocketRequest {

    /**
     * 源文件名
     */
    private String originalName;
}
