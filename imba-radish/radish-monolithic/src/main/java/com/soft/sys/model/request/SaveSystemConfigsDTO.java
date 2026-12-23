package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.util.Map;

/**
 * 批量保存系统配置请求
 */
@Schema(description = "批量保存系统配置")
@Data
@Alias(value = "SaveSystemConfigsDTO")
public class SaveSystemConfigsDTO {

    @Schema(description = "配置键值对：key -> value")
    @NotEmpty(message = "配置内容不能为空")
    @NotNull(message = "配置内容不能为空")
    private Map<String, String> values;
}
