package com.soft.sys.model.request;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.apache.ibatis.type.Alias;

@EqualsAndHashCode(callSuper = true)
@Data
@Schema(description = "获取流程目录列表请求参数")
@Alias(value = "GetProcessesDTO")
public class GetProcessesDTO extends PageDTO {

    @Schema(description = "关键字：编码/名称/说明")
    private String keyword;

    @Schema(description = "分类")
    private String category;

    @Schema(description = "状态：1启用 0停用")
    private Integer status;
}
