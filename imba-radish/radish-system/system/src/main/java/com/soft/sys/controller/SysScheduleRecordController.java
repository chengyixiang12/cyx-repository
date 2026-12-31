package com.soft.sys.controller;

import com.soft.sys.model.request.GetQuartzRecordListDTO;
import com.soft.sys.model.vo.GetLogDetailVO;
import com.soft.sys.model.vo.GetParamsVO;
import com.soft.sys.model.vo.GetQuartzRecordListVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.common.resultapi.R;
import com.soft.sys.service.SysScheduleRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @auther cyx
 *
 * @date 2026/04/24
 **/
@RestController
@RequestMapping(value = "/scheduleRecord")
@Tag(name = "定时任务执行记录")
@Slf4j
@Validated
@RequiredArgsConstructor
public class SysScheduleRecordController {

    private final SysScheduleRecordService sysScheduleRecordService;

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @PostMapping(value = "/getQuartzRecordList")
    @Operation(summary = "获取定时任务执行记录列表")
    public R<PageVO<GetQuartzRecordListVO>> getQuartzRecordList(@RequestBody GetQuartzRecordListDTO request) {
        PageVO<GetQuartzRecordListVO> pageVo = sysScheduleRecordService.getQuartzRecordList(request);
        return R.ok(pageVo);
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @GetMapping(value = "/getLogDetail")
    @Operation(summary = "获取定时任务详情")
    public R<GetLogDetailVO> getLogDetail(@RequestParam(value = "id") @NotNull(message = "id不能为空") Long id) {
        String logDetail = sysScheduleRecordService.getLogDetail(id);
        GetLogDetailVO getLogDetailVO = new GetLogDetailVO();
        getLogDetailVO.setLogDetail(logDetail);
        return R.ok(getLogDetailVO);
    }

    @PreAuthorize(value = "@cps.hasPermission('sys_quartz_view')")
    @GetMapping(value = "/getParams")
    @Operation(summary = "获取定时任务参数")
    public R<GetParamsVO> getParams(@RequestParam(value = "id") @NotNull(message = "id不能为空") Long id) {
        String params = sysScheduleRecordService.getParams(id);
        GetParamsVO getParamsVO = new GetParamsVO();
        getParamsVO.setParam(params);
        return R.ok(getParamsVO);
    }
}
