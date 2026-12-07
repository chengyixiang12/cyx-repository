package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * @Author: cyx
 * @Description: 
 * @DateTime: 2024/11/5 14:01
 **/
@Schema(description = "部门")
@Data
@Alias(value = "DeptVO")
public class DeptVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "编码")
    private String code;

    @Schema(description = "名称")
    private String name;

    @Schema(description = "父级主键")
    private String parentId;

    @Schema(description = "父级名称")
    private String parentName;

    @Schema(description = "部门负责人用户id（字符串，与前端下拉选项一致）")
    private String leaderId;
}
