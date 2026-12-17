package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 新增对话返回
 *
 * @author cyx
 * @date 2026-11-30
 */
@Data
@Schema(description = "新增对话返回")
public class SaveDialogueVO {

    @Schema(description = "新对话主键（雪花 id 以字符串返回，避免前端精度丢失）")
    private String id;
}
