package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 密钥详情（明文返回，仅在校验登录密码通过后下发）
 *
 * @author cyx
 */
@Data
@Schema(description = "密钥详情（明文）")
public class SecretKeyDetailVO {

    @Schema(description = "密钥类型：1-RSA（非对称），2-AES（对称）")
    private String secretType;

    @Schema(description = "公钥；RSA 时返回，AES 为空")
    private String publicKey;

    @Schema(description = "私钥；RSA 时为私钥，AES 时为对称密钥")
    private String privateKey;
}
