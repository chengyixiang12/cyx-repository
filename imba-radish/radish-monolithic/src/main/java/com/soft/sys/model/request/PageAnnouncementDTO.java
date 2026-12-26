package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;

/**
 * 公告分页查询请求参数
 *
 * @author cyx
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "公告分页查询请求参数")
@Alias(value = "PageAnnouncementDTO")
public class PageAnnouncementDTO extends PageDTO {

    @Schema(description = "关键字（标题/内容）")
    private String keyword;

    /**
     * 状态：1-已发布，0-草稿
     */
    @Schema(description = "状态：1-已发布，0-草稿")
    private Integer status;
}
