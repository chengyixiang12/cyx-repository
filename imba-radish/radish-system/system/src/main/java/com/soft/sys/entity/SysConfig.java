package com.soft.sys.entity;


import com.soft.common.mybatis.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 系统配置表：一行即一项完整配置定义（键、值、显示元数据与校验规则），
 * 表结构由 Flyway 维护，基础信息由启动监听器按 key 校验补缺，不允许删除。
 *
 * @TableName sys_config
 */
@EqualsAndHashCode(callSuper = true)
@TableName(value = "sys_config")
@Data
public class SysConfig extends BaseEntity {

    /**
     * 配置键
     */
    @TableField(value = "config_key")
    private String configKey;

    /**
     * 配置值
     */
    @TableField(value = "config_value")
    private String configValue;

    /**
     * 配置项显示名
     */
    @TableField(value = "config_label")
    private String configLabel;

    /**
     * 配置分组编码
     */
    @TableField(value = "config_group")
    private String configGroup;

    /**
     * 配置分组显示名
     */
    @TableField(value = "config_group_name")
    private String configGroupName;

    /**
     * 值类型：string / number / boolean
     */
    @TableField(value = "value_type")
    private String valueType;

    /**
     * 默认值：配置值为空时返回兜底
     */
    @TableField(value = "default_value")
    private String defaultValue;

    /**
     * 排序号，越小越靠前
     */
    @TableField(value = "sort_order")
    private Integer sortOrder;

    /**
     * 是否必填
     */
    @TableField(value = "required")
    private Boolean required;

    /**
     * 最大字符数（按 Unicode 码点计），0 表示不限制
     */
    @TableField(value = "max_length")
    private Integer maxLength;

    /**
     * 是否允许未登录页面读取（仍需通过代码侧公开白名单放行）
     */
    @TableField(value = "public_visible")
    private Boolean publicVisible;

    /**
     * 配置项说明
     */
    @TableField(value = "description")
    private String description;

    /**
     * 输入框占位提示
     */
    @TableField(value = "placeholder")
    private String placeholder;

    /**
     * 状态：1 启用，0 停用（停用项不出现在设置页与公开接口）
     */
    @TableField(value = "status")
    private Integer status;
}
