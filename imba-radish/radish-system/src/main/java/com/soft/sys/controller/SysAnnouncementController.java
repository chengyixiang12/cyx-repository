package com.soft.sys.controller;

import com.soft.common.annotation.SysLock;
import com.soft.common.annotation.SysLog;
import com.soft.common.constants.AnnouncementConstant;
import com.soft.common.enums.LogModuleEnum;
import com.soft.common.resultapi.R;
import com.soft.sys.model.request.EditAnnouncementDTO;
import com.soft.sys.model.request.EditAnnouncementStatusDTO;
import com.soft.sys.model.request.PageAnnouncementDTO;
import com.soft.sys.model.request.SaveAnnouncementDTO;
import com.soft.sys.model.vo.AnnouncementVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.service.SysAnnouncementService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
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

/**
 * 公告管理
 *
 * @author cyx
 */
@RequestMapping(value = "/announcement")
@RestController
@Tag(name = "公告")
@Validated
@RequiredArgsConstructor
public class SysAnnouncementController {

    private final SysAnnouncementService sysAnnouncementService;

    @PostMapping(value = "/page")
    @Operation(summary = "分页查询公告")
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_VIEW + "')")
    public R<PageVO<AnnouncementVO>> pageAnnouncements(@RequestBody PageAnnouncementDTO request) {
        return R.ok(sysAnnouncementService.pageAnnouncements(request));
    }

    @GetMapping
    @Operation(summary = "获取公告详情")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_VIEW + "')")
    public R<AnnouncementVO> getAnnouncement(@RequestParam("id") @NotNull(message = "主键不能为空") Long id) {
        return R.ok(sysAnnouncementService.getAnnouncement(id));
    }

    @SysLock(name = "announcement")
    @SysLog(value = "新增公告", module = LogModuleEnum.ANNOUNCEMENT)
    @PostMapping
    @Operation(summary = "新增公告")
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_ADD + "')")
    public R<Object> saveAnnouncement(@RequestBody @Valid SaveAnnouncementDTO request) {
        sysAnnouncementService.saveAnnouncement(request);
        return R.ok("添加成功");
    }

    @SysLock(name = "announcement")
    @SysLog(value = "编辑公告", module = LogModuleEnum.ANNOUNCEMENT)
    @PutMapping
    @Operation(summary = "编辑公告")
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_EDIT + "')")
    public R<Object> editAnnouncement(@RequestBody @Valid EditAnnouncementDTO request) {
        sysAnnouncementService.editAnnouncement(request);
        return R.ok("修改成功");
    }

    @SysLog(value = "发布/撤回公告", module = LogModuleEnum.ANNOUNCEMENT)
    @PutMapping(value = "/status")
    @Operation(summary = "发布/撤回公告")
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_EDIT + "')")
    public R<Object> updateStatus(@RequestBody @Valid EditAnnouncementStatusDTO request) {
        sysAnnouncementService.updateStatus(request);
        return R.ok("修改成功");
    }

    @SysLog(value = "删除公告", module = LogModuleEnum.ANNOUNCEMENT)
    @DeleteMapping
    @Operation(summary = "删除公告")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    @PreAuthorize("@cps.hasPermission('" + AnnouncementConstant.PERM_DEL + "')")
    public R<Object> deleteAnnouncement(@RequestParam("id") @NotNull(message = "主键不能为空") Long id) {
        sysAnnouncementService.deleteAnnouncement(id);
        return R.ok("删除成功");
    }
}
