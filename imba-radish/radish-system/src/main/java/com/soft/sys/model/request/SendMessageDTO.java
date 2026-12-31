package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * @auther cyx
 *  
 * @date 2024/11/15 19:04
 **/

@Data
@Schema(description = "发送消息请求参数")
@Alias(value = "SendMessageDTO")
public class SendMessageDTO {

    @Schema(description = "邮箱")
    private String email;
}
