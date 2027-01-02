package com.soft.sys.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 
 * @TableName sys_dict_data
 */
@EqualsAndHashCode(callSuper = true)
@TableName(value ="sys_dict_data")
@Data
public class SysDictData extends BaseEntity {

    /**
     * sys_dict_type的主键
     */
    @TableField(value = "dict_type_id")
    private Long dictTypeId;

    /**
     * 排序字段
     */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /**
     * 标签
     */
    @TableField(value = "label")
    private String label;

    /**
     * 键值
     */
    @TableField(value = "value")
    private String value;

    /**
     * 样式属性（其他样式扩展）
     */
    @TableField(value = "css_class")
    private String cssClass;

    /**
     * 表格回显样式
     */
    @TableField(value = "list_class")
    private String listClass;

    /**
     * 是否默认；1：是 0：否
     */
    @TableField(value = "is_default")
    private Integer isDefault;

    /**
     * 状态；1：启用；0：停用
     */
    @TableField(value = "status")
    private Integer status;

    /**
     * 备注
     */
    @TableField(value = "remark")
    private String remark;
}