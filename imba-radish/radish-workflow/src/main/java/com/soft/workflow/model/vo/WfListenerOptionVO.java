package com.soft.workflow.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 设计器可选的流程监听器：实现 FlowListener 的 Spring Bean。
 */
@Data
@Schema(description = "流程监听器选项")
public class WfListenerOptionVO {

    @Schema(description = "Spring Bean 名（DSL 中配置的值）")
    private String name;

    @Schema(description = "用途说明")
    private String description;
}
