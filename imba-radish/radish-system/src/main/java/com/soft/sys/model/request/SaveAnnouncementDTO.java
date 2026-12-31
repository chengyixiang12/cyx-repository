package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.time.LocalDateTime;

/**
 * 新增公告请求参数
 *
 * @author cyx
 */
@Data
@Schema(description = "新增公告")
@Alias(value = "SaveAnnouncementDTO")
public class SaveAnnouncementDTO {

    @Schema(description = "公告标题")
    @NotBlank(message = "公告标题不能为空")
    @Size(max = 255, message = "公告标题不能超过 255 个字符")
    private String title;

    @Schema(description = "公告内容")
    @NotBlank(message = "公告内容不能为空")
    @Size(max = 1000, message = "公告内容不能超过 1000 个字符")
    private String context;

    @Schema(description = "公布时间")
    @NotNull(message = "公布时间不能为空")
    private LocalDateTime publishTime;

    /**
     * 状态：1-已发布，0-草稿
     */
    @Schema(description = "状态：1-已发布，0-草稿")
    @NotNull(message = "公告状态不能为空")
    @Min(value = 0, message = "公告状态异常")
    @Max(value = 1, message = "公告状态异常")
    private Integer status;

    @Schema(description = "排序")
    private Long sortOrder;
}
