package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 登录页公告响应参数
 *
 * @author cyx
 */
@Data
@Schema(description = "登录页公告")
public class LoginAnnouncementVO {

    @Schema(description = "公告标题")
    private String title;

    @Schema(description = "公告内容")
    private String context;

    @Schema(description = "公布时间")
    private LocalDateTime publishTime;
}
