package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 编辑密钥请求参数
 *
 * @author cyx
 */
@Data
@Schema(description = "编辑密钥请求参数")
public class EditSecretKeyDTO {

    @NotNull(message = "密钥主键不能为空")
    @Schema(description = "密钥主键")
    private Long id;

    @Schema(description = "用途类型；对应字典 key_type")
    private Integer type;

    @Schema(description = "描述")
    private String description;
}
