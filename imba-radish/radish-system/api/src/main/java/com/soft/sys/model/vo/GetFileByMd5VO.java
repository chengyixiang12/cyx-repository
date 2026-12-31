package com.soft.sys.model.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 *
 * @author cyx
 * @date 2026-11-29
 */
@Data
@Schema(description = "根据md5获取文件")
public class GetFileByMd5VO {

    @Schema(description = "id")
    private String id;
}
