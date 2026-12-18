package com.soft.sys.controller;

import com.soft.common.annotation.SysLock;
import com.soft.common.annotation.SysLog;
import com.soft.common.enums.LogModuleEnum;
import com.soft.common.resultapi.R;
import com.soft.sys.model.request.EditRegionDTO;
import com.soft.sys.model.request.GetRegionsDTO;
import com.soft.sys.model.request.ImportRegionDTO;
import com.soft.sys.model.request.SaveRegionDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.RegionImportResultVO;
import com.soft.sys.model.vo.RegionTreeVO;
import com.soft.sys.model.vo.RegionVO;
import com.soft.sys.service.SysRegionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 行政区划
 *
 * @author cyx
 * @date 2026-12-18
 */
@RestController
@RequestMapping(value = "/region")
@Tag(name = "行政区划")
@Slf4j
@Validated
@RequiredArgsConstructor
public class SysRegionController {

    private final SysRegionService sysRegionService;

    @GetMapping(value = "/getRegionTree")
    @Operation(summary = "获取行政区划树")
    public R<List<RegionTreeVO>> getRegionTree(
            @Parameter(name = "parentId", description = "根节点主键，不传返回全部顶级区划", in = ParameterIn.QUERY)
            @RequestParam(value = "parentId", required = false) Long parentId,
            @Parameter(name = "maxLevel", description = "最大层级，默认 3", in = ParameterIn.QUERY)
            @RequestParam(value = "maxLevel", required = false) Integer maxLevel) {
        return R.ok(sysRegionService.getRegionTree(parentId, maxLevel));
    }

    @GetMapping(value = "/getChildren")
    @Operation(summary = "获取直接下级区划（懒加载）")
    public R<List<RegionTreeVO>> getChildren(
            @Parameter(name = "parentId", description = "父级主键，不传查顶级区划", in = ParameterIn.QUERY)
            @RequestParam(value = "parentId", required = false) Long parentId) {
        return R.ok(sysRegionService.getChildren(parentId));
    }

    @PostMapping(value = "/getRegions")
    @Operation(summary = "分页查询行政区划")
    public R<PageVO<RegionVO>> getRegions(@RequestBody GetRegionsDTO request) {
        return R.ok(sysRegionService.getRegions(request));
    }

    @GetMapping
    @Operation(summary = "获取行政区划详情")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    public R<RegionVO> getRegion(
            @RequestParam(value = "id", required = false) @NotNull(message = "id不能为空") Long id) {
        return R.ok(sysRegionService.getRegion(id));
    }

    @SysLock(name = "region")
    @SysLog(value = "添加行政区划", module = LogModuleEnum.REGION)
    @PreAuthorize(value = "@cps.hasPermission('sys_region_add')")
    @PostMapping
    @Operation(summary = "添加行政区划")
    public R<Object> saveRegion(@RequestBody @Valid SaveRegionDTO request) {
        sysRegionService.saveRegion(request);
        return R.ok("添加成功");
    }

    @SysLock(name = "region")
    @SysLog(value = "编辑行政区划", module = LogModuleEnum.REGION)
    @PreAuthorize(value = "@cps.hasPermission('sys_region_edit')")
    @PutMapping
    @Operation(summary = "编辑行政区划")
    public R<Object> editRegion(@RequestBody @Valid EditRegionDTO request) {
        sysRegionService.editRegion(request);
        return R.ok("修改成功");
    }

    @SysLock(name = "region")
    @SysLog(value = "删除行政区划", module = LogModuleEnum.REGION)
    @PreAuthorize(value = "@cps.hasPermission('sys_region_del')")
    @DeleteMapping
    @Operation(summary = "删除行政区划（级联删除下级）")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    public R<Object> deleteRegion(
            @RequestParam(value = "id", required = false) @NotNull(message = "id不能为空") Long id) {
        sysRegionService.deleteRegion(id);
        return R.ok("删除成功");
    }

    @SysLock(name = "region")
    @SysLog(value = "导入行政区划", module = LogModuleEnum.REGION, requestParam = false, responseParam = false)
    @PreAuthorize(value = "@cps.hasPermission('sys_region_import')")
    @PostMapping(value = "/import")
    @Operation(summary = "批量导入行政区划（按编码 upsert）")
    public R<RegionImportResultVO> importRegions(@RequestBody List<ImportRegionDTO> list) {
        return R.ok(sysRegionService.importRegions(list));
    }
}
