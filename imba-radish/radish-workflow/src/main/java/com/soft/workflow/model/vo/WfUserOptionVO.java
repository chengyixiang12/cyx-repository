package com.soft.workflow.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @auther cyx
 *  审批人下拉选项
 * @date 2026/11/19 11:30
 **/
@Data
@Schema(description = "审批人下拉选项")
public class WfUserOptionVO {

    @Schema(description = "用户id")
    private String id;

    @Schema(description = "昵称")
    private String nickname;
}
