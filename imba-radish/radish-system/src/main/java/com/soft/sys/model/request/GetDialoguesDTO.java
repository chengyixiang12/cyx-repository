package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * @auther cyx
 *  
 * @date 2025/5/30 14:53
 **/
@EqualsAndHashCode(callSuper = true)
@Schema(description = "获取历史对话列表请求参数")
@Data
@Alias(value = "GetDialoguesDTO")
public class GetDialoguesDTO extends PageDTO {

    @Schema(description = "关键字")
    private String keyword;

    @Schema(description = "最后消息开始时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastMessageStartTime;

    @Schema(description = "最后消息结束时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastMessageEndTime;
}
