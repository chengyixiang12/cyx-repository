package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;

/**
 * 编辑公告请求参数
 *
 * @author cyx
 */
@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "编辑公告")
@Alias(value = "EditAnnouncementDTO")
public class EditAnnouncementDTO extends SaveAnnouncementDTO {

    @Schema(description = "主键")
    @NotNull(message = "主键不能为空")
    private Long id;
}
