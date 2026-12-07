package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.apache.ibatis.type.Alias;

@Data
@Schema(description = "导入引擎流程定义 JSON")
@Alias(value = "ImportProcessDefDTO")
public class ImportProcessDefDTO {

    @NotBlank(message = "流程编码不能为空")
    @Schema(description = "流程编码")
    private String processKey;

    @NotBlank(message = "定义 JSON 不能为空")
    @Schema(description = "warm-flow 流程定义 JSON（flowCode/flowName 会被覆盖为目录中的值）")
    private String definitionJson;
}
