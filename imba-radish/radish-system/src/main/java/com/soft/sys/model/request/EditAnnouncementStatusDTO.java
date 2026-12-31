package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * 发布/撤回草稿请求参数
 *
 * @author cyx
 */
@Data
@Schema(description = "修改公告状态")
@Alias(value = "EditAnnouncementStatusDTO")
public class EditAnnouncementStatusDTO {

    @Schema(description = "主键")
    @NotNull(message = "主键不能为空")
    private Long id;

    /**
     * 状态：1-已发布，0-草稿
     */
    @Schema(description = "状态：1-已发布，0-草稿")
    @NotNull(message = "公告状态不能为空")
    @Min(value = 0, message = "公告状态异常")
    @Max(value = 1, message = "公告状态异常")
    private Integer status;
}
