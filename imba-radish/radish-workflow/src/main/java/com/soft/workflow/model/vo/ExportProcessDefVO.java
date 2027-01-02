package com.soft.workflow.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 导出的引擎流程定义 JSON。
 *
 * @author cyx
 * @date 2026-12-09
 */
@Data
@Schema(description = "导出的引擎流程定义 JSON")
public class ExportProcessDefVO {

    @Schema(description = "流程定义 DSL JSON")
    private String definitionJson;
}
