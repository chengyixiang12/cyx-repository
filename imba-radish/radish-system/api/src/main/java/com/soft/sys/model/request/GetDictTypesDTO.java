package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * @auther cyx
 *  
 * @date 2025/4/23 18:11
 **/

@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取字典类型列表请求参数")
public class GetDictTypesDTO extends PageDTO {

    @Schema(description = "关键字")
    private String keyword;

    @Schema(description = "状态；1：启用；0：禁用")
    private Integer status;
}
