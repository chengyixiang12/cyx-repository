package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.time.LocalDateTime;

/**
 * 公告响应参数
 *
 * @author cyx
 */
@Data
@Schema(description = "公告")
@Alias(value = "AnnouncementVO")
public class AnnouncementVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "公告标题")
    private String title;

    @Schema(description = "公告内容")
    private String context;

    @Schema(description = "公布时间")
    private LocalDateTime publishTime;

    /**
     * 状态：1-已发布，0-草稿
     */
    @Schema(description = "状态：1-已发布，0-草稿")
    private Integer status;

    @Schema(description = "排序")
    private Long sortOrder;

    @Schema(description = "创建时间")
    private LocalDateTime createTime;

    @Schema(description = "修改时间")
    private LocalDateTime updateTime;
}
