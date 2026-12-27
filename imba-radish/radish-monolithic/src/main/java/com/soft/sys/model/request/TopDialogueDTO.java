package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.ibatis.type.Alias;

@Data
@Schema(description = "对话置顶请求参数")
@Alias(value = "TopDialogueDTO")
public class TopDialogueDTO {

    @NotNull(message = "主键不能为空")
    @Schema(description = "主键")
    private Long id;

    @NotNull(message = "置顶标识不能为空")
    @Min(value = 0, message = "置顶标识只能为0或1")
    @Max(value = 1, message = "置顶标识只能为0或1")
    @Schema(description = "置顶标识；1：置顶；0：不置顶")
    private Integer topFlag;
}
