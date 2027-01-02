package com.soft.workflow.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 *
 * @author cyx
 * @date 2026-12-09
 */
@Data
@Schema(description = "获取设计器可编辑的定义id（最新版本）")
public class DesignDefinitionIdVO {

    @Schema(description = "设计器可编辑的定义id")
    private String designDefinitionId;
}
