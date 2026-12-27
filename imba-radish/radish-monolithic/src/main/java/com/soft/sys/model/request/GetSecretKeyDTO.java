package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 获取密钥请求参数（需校验当前登录用户密码）
 *
 * @author cyx
 */
@Data
@Schema(description = "获取密钥请求参数")
public class GetSecretKeyDTO {

    @NotNull(message = "密钥主键不能为空")
    @Schema(description = "密钥主键")
    private Long id;

    @NotBlank(message = "密码不能为空")
    @Schema(description = "当前登录用户密码（RSA 公钥加密后的密文）")
    private String password;
}
