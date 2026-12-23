package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 滑块验证码校验请求参数
 *
 * @author cyx
 */
@Data
@Schema(description = "滑块验证码校验请求参数")
public class SliderVerifyDTO {

    @Schema(description = "唯一标识")
    @NotBlank(message = "唯一标识不能为空")
    @Size(min = 15, max = 20, message = "唯一标识范围异常")
    private String uuid;

    @Schema(description = "拼图横向拖动距离（相对画布像素）")
    @NotNull(message = "拖动位置不能为空")
    private Double x;
}
