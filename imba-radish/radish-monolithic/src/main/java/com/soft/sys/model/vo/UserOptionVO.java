package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.apache.ibatis.type.Alias;

/**
 * 用户下拉选项：部门负责人、审批人等「选一个启用用户」的场景共用。
 *
 * <p>id 统一以字符串返回，与项目其它主键的 JSON 形式保持一致，
 * 避免前端用 number 承接大整数时精度丢失、以及下拉 value 类型不匹配导致回显失败。</p>
 *
 * @author cyx
 * @since 2026-12-02
 */
@Data
@Schema(description = "用户下拉选项")
@Alias(value = "UserOptionVO")
public class UserOptionVO {

    @Schema(description = "用户id")
    private String id;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "昵称（为空时回退为用户名）")
    private String nickname;
}
