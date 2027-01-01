package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @auther cyx
 *  
 * @date 2025/5/30 16:25
 **/
@Schema(description = "新增对话请求参数")
@Data
public class SaveDialogueDTO {

    @Schema(description = "标题")
    private String title;
}
