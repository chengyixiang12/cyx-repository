package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 修改密钥状态请求参数
 *
 * @author cyx
 */
@Data
@Schema(description = "修改密钥状态请求参数")
public class UpdateSecretKeyStatusDTO {

    @NotNull(message = "密钥主键不能为空")
    @Schema(description = "密钥主键")
    private Long id;

    @NotNull(message = "状态不能为空")
    @Schema(description = "状态：对应字典 status，1-启用，0-停用")
    private Integer status;
}
