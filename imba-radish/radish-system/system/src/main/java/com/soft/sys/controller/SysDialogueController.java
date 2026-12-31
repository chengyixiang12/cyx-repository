package com.soft.sys.controller;

import com.soft.sys.model.request.GetDialoguesDTO;
import com.soft.sys.model.request.RenameDTO;
import com.soft.sys.model.request.SaveDialogueDTO;
import com.soft.sys.model.request.TopDialogueDTO;
import com.soft.sys.model.vo.GetDialoguesVO;
import com.soft.sys.model.vo.GetTitleVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.SaveDialogueVO;
import com.soft.common.resultapi.R;
import com.soft.sys.service.SysDialogueService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * @auther cyx
 *  
 * @date 2025/5/30 14:38
 **/

@RestController
@RequestMapping(value = "/dialogue")
@Tag(name = "历史对话")
@Slf4j
@Validated
public class SysDialogueController {

    private final SysDialogueService sysDialogueService;

    public SysDialogueController(SysDialogueService sysDialogueService) {
        this.sysDialogueService = sysDialogueService;
    }

    @PostMapping(value = "/getDialogues")
    @Operation(summary = "获取历史对话列表")
    public R<PageVO<GetDialoguesVO>> getDialogues(@RequestBody GetDialoguesDTO request) {
        PageVO<GetDialoguesVO> pageVo = sysDialogueService.getDialogues(request);
        return R.ok(pageVo);
    }

    @PostMapping(value = "/saveDialogue")
    @Operation(summary = "新增对话")
    public R<SaveDialogueVO> saveDialogue(@RequestBody SaveDialogueDTO request) {
        Long id = sysDialogueService.saveDialogue(request);
        // 雪花 id 以字符串装进 VO 返回：避开 R.ok(String) 进 msg 的重载陷阱，也避免前端 Long 精度丢失
        SaveDialogueVO vo = new SaveDialogueVO();
        vo.setId(String.valueOf(id));
        return R.ok(vo);
    }

    @DeleteMapping(value = "/deleteDialogue")
    @Operation(summary = "删除对话")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    public R<Object> deleteDialogue(@RequestParam(value = "id", required = false) @NotNull(message = "主键不能为空") Long id) {
        sysDialogueService.deleteDialogue(id);
        return R.ok("删除成功");
    }

    @PutMapping(value = "/rename")
    @Operation(summary = "重命名")
    public R<Object> rename(@RequestBody @Valid RenameDTO request) {
        sysDialogueService.rename(request);
        return R.ok("重命名成功");
    }

    @PutMapping(value = "/top")
    @Operation(summary = "置顶/取消置顶")
    public R<Object> updateTop(@RequestBody @Valid TopDialogueDTO request) {
        sysDialogueService.updateTop(request);
        return R.ok(Integer.valueOf(1).equals(request.getTopFlag()) ? "置顶成功" : "已取消置顶");
    }

    @GetMapping(value = "/getTitle")
    @Operation(summary = "获取标题")
    public R<GetTitleVO> getTitle(@RequestParam(value = "id", required = false) @NotNull(message = "主键不能为空") Long id) {
        GetTitleVO getTitleVo = sysDialogueService.getTitle(id);
        return R.ok(getTitleVo);
    }
}
