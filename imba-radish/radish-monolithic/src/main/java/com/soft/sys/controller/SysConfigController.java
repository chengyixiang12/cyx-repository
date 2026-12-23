package com.soft.sys.controller;

import com.soft.common.annotation.SysLock;
import com.soft.common.annotation.SysLog;
import com.soft.common.enums.LogModuleEnum;
import com.soft.common.resultapi.R;
import com.soft.sys.model.request.SaveSystemConfigItemDTO;
import com.soft.sys.model.request.SaveSystemConfigsDTO;
import com.soft.sys.model.vo.SystemConfigItemVO;
import com.soft.sys.service.SysConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 系统配置
 */
@RestController
@RequestMapping(value = "/systemConfig")
@Tag(name = "系统配置")
@Slf4j
@Validated
@RequiredArgsConstructor
public class SysConfigController {

    private final SysConfigService sysConfigService;

    @GetMapping(value = "/public")
    @Operation(summary = "获取公开的系统配置（免登录，供认证页与全站品牌展示）")
    public R<Map<String, String>> getPublicConfigs() {
        return R.ok(sysConfigService.getPublicConfigs());
    }

    @GetMapping(value = "/list")
    @PreAuthorize(value = "@cps.hasPermission('sys_config_view')")
    @Operation(summary = "获取系统配置列表（含配置项元数据与当前值）")
    public R<List<SystemConfigItemVO>> listConfigs() {
        return R.ok(sysConfigService.listConfigs());
    }

    @SysLock(name = "systemConfig")
    @SysLog(value = "修改系统配置", module = LogModuleEnum.SYSTEM_CONFIG)
    @PreAuthorize(value = "@cps.hasPermission('sys_config_edit')")
    @PutMapping
    @Operation(summary = "批量保存系统配置值")
    public R<Object> saveConfigs(@RequestBody @Valid SaveSystemConfigsDTO request) {
        sysConfigService.saveConfigs(request.getValues());
        return R.ok("保存成功");
    }

    @SysLock(name = "systemConfig")
    @SysLog(value = "新增或编辑系统配置项", module = LogModuleEnum.SYSTEM_CONFIG)
    @PreAuthorize(value = "@cps.hasPermission('sys_config_edit')")
    @PostMapping(value = "/item")
    @Operation(summary = "新增系统配置项（含元数据）")
    public R<Object> createConfigItem(@RequestBody @Valid SaveSystemConfigItemDTO request) {
        request.setId(null);
        sysConfigService.saveConfigItem(request);
        return R.ok("新增成功");
    }

    @SysLock(name = "systemConfig")
    @SysLog(value = "新增或编辑系统配置项", module = LogModuleEnum.SYSTEM_CONFIG)
    @PreAuthorize(value = "@cps.hasPermission('sys_config_edit')")
    @PutMapping(value = "/item")
    @Operation(summary = "编辑系统配置项（含元数据与启停状态）")
    public R<Object> updateConfigItem(@RequestBody @Valid SaveSystemConfigItemDTO request) {
        if (request.getId() == null) {
            return R.fail("配置项 ID 不能为空");
        }
        sysConfigService.saveConfigItem(request);
        return R.ok("保存成功");
    }
}
