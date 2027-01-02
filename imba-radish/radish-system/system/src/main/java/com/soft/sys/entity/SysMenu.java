package com.soft.sys.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 菜单信息表
 * @TableName sys_menu
 */
@EqualsAndHashCode(callSuper = true)
@TableName(value ="sys_menu")
@Data
public class SysMenu extends BaseEntity {

    /**
     * 父菜单ID，顶级菜单的父ID通常为0
     */
    @TableField(value = "parent_id")
    private Long parentId;

    /**
     * 菜单名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 前端路由路径
     */
    @TableField(value = "path")
    private String path;

    /**
     * 前端组件路径
     */
    @TableField(value = "component")
    private String component;

    /**
     * 菜单图标（如字体图标类名）
     */
    @TableField(value = "icon")
    private String icon;

    /**
     * 菜单类型：0-目录，1-菜单，2-按钮
     */
    @TableField(value = "type")
    private String type;

    /**
     * 排序号，数字越小，排序越靠前
     */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /**
     * 菜单状态：0-禁用，1-启用
     */
    @TableField(value = "status")
    private String status;

    /**
     * 是否显示：0-隐藏，1-显示
     */
    @TableField(value = "visible")
    private String visible;

    /**
     * 是否在首页快捷入口展示：0-不展示，1-展示
     */
    @TableField(value = "quick_entry_flag")
    private String quickEntryFlag;

    /**
     * 备注信息
     */
    @TableField(value = "remark")
    private String remark;
}