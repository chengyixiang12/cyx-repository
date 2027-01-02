package com.soft.sys.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 
 * @TableName sys_dept
 */
@EqualsAndHashCode(callSuper = true)
@TableName(value ="sys_dept")
@Data
public class SysDept extends BaseEntity {
    /**
     * 父级id
     */
    @TableField(value = "parent_id")
    private Long parentId;

    /**
     * 部门负责人用户id（组织架构增量；未配置时按父级部门向上查找）
     *
     * <p>ALWAYS 是为了让前端清空负责人时能把这个字段真正写成 NULL——
     * updateById 默认 NOT_NULL 策略会跳过 null 值，导致「清空」保存无效。</p>
     */
    @TableField(value = "leader_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long leaderId;

    /**
     * 排序字段
     */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /**
     * 部门编码
     */
    @TableField(value = "code")
    private String code;

    /**
     * 部门名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 层级
     */
    @TableField(value = "level")
    private String level;
}