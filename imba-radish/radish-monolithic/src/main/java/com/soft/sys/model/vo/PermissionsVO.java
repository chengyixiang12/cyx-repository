package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * @auther cyx
 *  
 * @date 2024/11/20 14:43
 **/
@Data
@Schema(description = "获取权限列表响应参数")
public class PermissionsVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "权限编码")
    private String code;

    @Schema(description = "权限名称")
    private String name;

    @Schema(description = "状态；1：启用；0：禁用")
    private String status;

    @Schema(description = "类型")
    private String type;

    @Schema(description = "描述")
    private String description;
}
