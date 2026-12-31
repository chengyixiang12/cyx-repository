package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * @auther cyx
 *  
 * @date 2024/11/16 19:56
 **/
@Data
@Schema(description = "编辑菜单请求参数")
@Alias(value = "EditMenuDTO")
public class EditMenuDTO {

    @Schema(description = "主键")
    @NotNull(message = "主键不能不能为空")
    private Long id;

    @Schema(description = "父级id，若为根节点则不传")
    private Long parentId;

    @Schema(description = "菜单名称")
    @NotBlank(message = "菜单名称不能为空")
    private String name;

    @Schema(description = "前端路由路径")
    private String path;

    @Schema(description = "前端组件路径")
    private String component;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "菜单类型：字典 menu_type 的 value（1-模块，2-目录，3-菜单，4-按钮）")
    @NotBlank(message = "菜单类型不能为空")
    private String type;

    @Schema(description = "排序号，数字越小，排序越靠前")
    private Integer sortOrder;

    @Schema(description = "是否显示：0-隐藏，1-显示")
    private Integer visible;

    @Schema(description = "是否在首页快捷入口展示：0-不展示，1-展示")
    private String quickEntryFlag;

    @Schema(description = "备注信息")
    private String remark;
}
