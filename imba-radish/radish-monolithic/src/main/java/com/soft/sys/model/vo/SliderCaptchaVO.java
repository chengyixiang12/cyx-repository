package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 滑块验证码响应参数
 *
 * <p>注意：缺口横向坐标 targetX 仅保存在服务端 Redis，绝不下发给前端。</p>
 *
 * @author cyx
 */
@Data
@Schema(description = "滑块验证码响应参数")
public class SliderCaptchaVO {

    @Schema(description = "唯一标识")
    private String uuid;

    @Schema(description = "背景图（含缺口）data URI")
    private String bgImage;

    @Schema(description = "拼图切片 data URI")
    private String pieceImage;

    @Schema(description = "拼图纵向坐标（相对画布）")
    private Integer pieceY;

    @Schema(description = "拼图切片透明留白")
    private Integer piecePadding;

    @Schema(description = "拼图切片宽度")
    private Integer pieceWidth;

    @Schema(description = "拼图切片高度")
    private Integer pieceHeight;

    @Schema(description = "画布宽度")
    private Integer canvasWidth;

    @Schema(description = "画布高度")
    private Integer canvasHeight;
}
