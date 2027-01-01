package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  获取密钥列表请求参数
 * @date 2025/7/15
 **/

@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取密钥列表请求参数")
public class GetSecretKeyListDTO extends PageDTO {

    @Schema(description = "密钥类型")
    private Integer type;

    @Schema(description = "算法类型：1-RSA（非对称），2-AES（对称）")
    private String secretType;

    @Schema(description = "状态：对应字典 status，1-启用，0-停用")
    private Integer status;
}
