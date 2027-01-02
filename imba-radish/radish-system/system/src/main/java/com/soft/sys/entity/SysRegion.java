package com.soft.sys.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 行政区划表（省 / 市 / 区县 / 乡镇街道 / 村社区 五级，parent_id 为 NULL 表示顶级）
 *
 * @author cyx
 * @date 2026-12-18
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_region")
public class SysRegion extends BaseEntity {

    /**
     * 父级区划主键；NULL 表示顶级区划
     *
     * <p>ALWAYS 是为了编辑时清空上级（改为顶级区划）能真正写入 NULL——
     * updateById 默认 NOT_NULL 策略会跳过 null 值。</p>
     */
    @TableField(value = "parent_id", updateStrategy = FieldStrategy.ALWAYS)
    private Long parentId;

    /**
     * 行政区划代码（6 位省/市/县，9 位乡镇街道，12 位村社区）
     */
    @TableField(value = "code")
    private String code;

    /**
     * 区划名称
     */
    @TableField(value = "name")
    private String name;

    /**
     * 简称 / 别名（如「北京」「京」），便于模糊匹配
     */
    @TableField(value = "short_name", updateStrategy = FieldStrategy.ALWAYS)
    private String shortName;

    /**
     * 层级：1 省级 2 地级 3 县级 4 乡镇街道 5 村社区（由父级自动计算，不信任前端传值）
     */
    @TableField(value = "level")
    private Integer level;

    /**
     * 经度
     */
    @TableField(value = "longitude", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal longitude;

    /**
     * 纬度
     */
    @TableField(value = "latitude", updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal latitude;

    /**
     * 排序
     */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /**
     * 状态：1 启用 0 停用
     */
    @TableField(value = "status")
    private Integer status;

    /**
     * 备注
     */
    @TableField(value = "remark", updateStrategy = FieldStrategy.ALWAYS)
    private String remark;
}
