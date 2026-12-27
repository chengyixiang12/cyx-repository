package com.soft.sys.model.vo;

import com.soft.common.model.ctf.MenuTree;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

import java.util.ArrayList;
import java.util.List;

/**
 * @auther cyx
 *  
 * @date 2025/4/19 23:07
 **/

@Data
@Schema(description = "父级菜单级联选择结构")
@Alias(value = "GetSelectMenuVO")
public class GetSelectMenuVO implements MenuTree<GetSelectMenuVO> {

    @Schema(description = "菜单主键")
    private String id;

    @Schema(description = "菜单名称")
    private String name;

    @Schema(description = "上级菜单")
    private String parentId;

    @Schema(description = "菜单类型")
    private String type;

    @Schema(description = "排序")
    private Integer sortOrder;

    @Schema(description = "是否不可选为父级（仅用于展开下级路径）")
    private Boolean disabled = false;

    @Schema(description = "子集")
    private List<GetSelectMenuVO> children = new ArrayList<>();
}
