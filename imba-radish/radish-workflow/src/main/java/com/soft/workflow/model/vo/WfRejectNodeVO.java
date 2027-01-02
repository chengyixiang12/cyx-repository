package com.soft.workflow.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 可驳回节点选项：仅列本实例已办理过的任务节点，避免驳回到未走过的分支。
 */
@Data
@Schema(description = "可驳回节点选项")
public class WfRejectNodeVO {

    @Schema(description = "节点id（DSL 中的节点标识）")
    private String nodeKey;

    @Schema(description = "节点名称")
    private String nodeName;
}
