package com.soft.common.mybatis;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 公共实体基类（MyBatis-Plus 审计字段约定）。
 *
 * <p>系统与工作流模块的业务实体统一继承本类：主键 {@code id}（全局 {@code id-type: assign_id}），
 * 审计字段 {@code createBy/createTime/updateBy/updateTime} 由 {@code CommonMetaObjectHandler}
 * 自动填充；{@code delFlag} 仅兼容历史数据，逻辑删除已停用（插入恒为 0、不参与查询）。</p>
 *
 * @author cyq
 * @date 2025/11/1
 */
@Data
public abstract class BaseEntity {

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 创建人
     */
    @TableField(value = "create_by", fill = FieldFill.INSERT)
    private Long createBy;

    /**
     * 创建时间
     */
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 修改人
     */
    @TableField(value = "update_by", fill = FieldFill.INSERT_UPDATE)
    private Long updateBy;

    /**
     * 修改时间
     */
    @TableField(value = "update_time", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记（已停用逻辑删除，字段保留仅为兼容历史数据，插入时恒为 0，不参与任何查询条件）
     */
    @TableField(value = "del_flag", fill = FieldFill.INSERT)
    private Integer delFlag;
}
