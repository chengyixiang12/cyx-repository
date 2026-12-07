package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.util.ArrayList;
import java.util.List;

/**
 * @Author: cyx
 * @Description: 
 * @DateTime: 2024/10/26 10:10
 **/

@Data
@Schema(description = "组织架构")
@Alias(value = "DeptTreeVO")
public class DeptTreeVO {

    @Schema(description = "主键")
    private String id;

    @Schema(description = "部门编码")
    private String code;

    @Schema(description = "部门名称")
    private String name;

    @Schema(description = "父级id", hidden = true)
    private String parentId;

    @Schema(description = "部门负责人用户id")
    private String leaderId;

    @Schema(description = "部门负责人显示名")
    private String leaderName;

    @Schema(description = "子节点")
    private List<DeptTreeVO> children = new ArrayList<>();

    @Schema(description = "用户", hidden = true)
    private List<DeptUserVO> users = new ArrayList<>();
}
