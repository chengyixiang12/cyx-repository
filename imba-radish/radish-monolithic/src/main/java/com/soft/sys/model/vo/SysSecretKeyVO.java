package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.time.LocalDateTime;

/**
 * @auther cyx
 *  密钥列表响应参数
 * @date 2025/7/15
 **/

@Data
@Schema(description = "密钥列表响应参数")
@Alias(value = "SysSecretKeyVO")
public class SysSecretKeyVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "类型")
    private Integer type;

    @Schema(description = "密钥类型")
    private String secretType;

    @Schema(description = "描述")
    private String description;

    @Schema(description = "状态；对应字典 status：1-启用，0-停用")
    private Integer status;

    @Schema(description = "更新者")
    private String updateBy;

    @Schema(description = "更新时间")
    private LocalDateTime updateTime;
}
