package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * @Author: cyx
 * @Description: 
 * @DateTime: 2025/4/22 22:58
 **/

@Data
@Schema(description = "获取角色的下拉框数据响应参数")
@Alias(value = "GetRoleSelectVO")
public class GetRoleSelectVO {

    @Schema(description = "主键")
    private String id;

    /** 角色编码：流程节点 role:{code} 表达式依赖它，不能只给 id */
    @Schema(description = "角色编码")
    private String code;

    @Schema(description = "名称")
    private String name;
}
