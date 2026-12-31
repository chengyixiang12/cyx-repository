package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.time.LocalDateTime;

/**
 * @auther cyx
 *  
 * @date 2025/5/30 14:44
 **/
@Schema(description = "获取历史对话列表响应参数")
@Data
@Alias(value = "GetDialoguesVO")
public class GetDialoguesVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "创建人")
    private String createBy;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "标题")
    private String title;

    @Schema(description = "置顶标识；1：置顶；0：不置顶")
    private Integer topFlag;

    @Schema(description = "最后消息时间")
    private LocalDateTime lastMessageTime;

    @Schema(description = "最后消息摘要")
    private String lastMessagePreview;

    @Schema(description = "消息条数")
    private Integer messageCount;
}
