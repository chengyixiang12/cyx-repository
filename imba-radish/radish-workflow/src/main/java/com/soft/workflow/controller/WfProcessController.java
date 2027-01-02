package com.soft.workflow.controller;

import com.soft.common.annotation.SysLock;
import com.soft.common.annotation.SysLog;
import com.soft.common.enums.LogModuleEnum;
import com.soft.common.resultapi.R;
import com.soft.workflow.model.request.EditProcessDTO;
import com.soft.workflow.model.request.GetProcessesDTO;
import com.soft.workflow.model.request.ImportProcessDefDTO;
import com.soft.workflow.model.request.SaveProcessDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.workflow.model.vo.*;
import com.soft.workflow.service.WfProcessService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.util.List;

/**
 * 流程定义管理：流程目录（wf_process）+ 引擎定义发布状态。
 *
 * <p>与 {@code WorkflowController} 分开：那边是运行期门面（待办/发起/办理），
 * 这边是设计期配置，权限与操作对象都不同。</p>
 */
@RestController
@RequestMapping(value = "/workflow/process")
@Tag(name = "流程定义管理")
@Validated
@RequiredArgsConstructor
public class WfProcessController {

    private final WfProcessService wfProcessService;

    @PostMapping(value = "/getProcesses")
    @Operation(summary = "获取流程目录列表")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_page')")
    public R<PageVO<WfProcessVO>> getProcesses(@RequestBody GetProcessesDTO request) {
        return R.ok(wfProcessService.getProcesses(request));
    }

    @GetMapping(value = "/getProcess")
    @Operation(summary = "获取流程目录详情")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_page')")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    public R<WfProcessVO> getProcess(@RequestParam("id") @NotNull(message = "id不能为空") Long id) {
        return R.ok(wfProcessService.getProcess(id));
    }

    /** 发起流程下拉专用：权限与发起动作一致，普通发起人也能拉到选项 */
    @GetMapping(value = "/getOptions")
    @Operation(summary = "获取可发起的流程选项")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_start')")
    public R<List<WfProcessOptionVO>> getOptions() {
        return R.ok(wfProcessService.getOptions());
    }

    @SysLock(name = "workflow")
    @SysLog(value = "新增流程定义", module = LogModuleEnum.WORKFLOW)
    @PostMapping
    @Operation(summary = "新增流程定义")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_add')")
    public R<Object> save(@RequestBody @Valid SaveProcessDTO request) {
        wfProcessService.saveProcess(request);
        return R.ok("添加成功");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "编辑流程定义", module = LogModuleEnum.WORKFLOW)
    @PutMapping
    @Operation(summary = "编辑流程定义")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<Object> edit(@RequestBody @Valid EditProcessDTO request) {
        wfProcessService.editProcess(request);
        return R.ok("修改成功");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "删除流程定义", module = LogModuleEnum.WORKFLOW)
    @DeleteMapping
    @Operation(summary = "删除流程定义")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_del')")
    @Parameter(name = "id", description = "主键", required = true, in = ParameterIn.QUERY)
    public R<Object> delete(@RequestParam("id") @NotNull(message = "id不能为空") Long id) {
        wfProcessService.deleteProcess(id);
        return R.ok("删除成功");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "启停流程定义", module = LogModuleEnum.WORKFLOW)
    @PutMapping(value = "/toggleStatus")
    @Operation(summary = "启用/停用流程")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<Object> toggleStatus(@RequestParam("id") @NotNull(message = "id不能为空") Long id,
                                  @RequestParam("status") @NotNull(message = "status不能为空") Integer status) {
        wfProcessService.toggleStatus(id, status);
        return R.ok(status == 1 ? "已启用" : "已停用");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "发布流程定义", module = LogModuleEnum.WORKFLOW)
    @PostMapping(value = "/publish")
    @Operation(summary = "发布流程定义（最新版本）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_publish')")
    public R<Object> publish(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        wfProcessService.publish(processKey);
        return R.ok("发布成功");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "取消发布流程定义", module = LogModuleEnum.WORKFLOW)
    @PostMapping(value = "/unpublish")
    @Operation(summary = "取消发布流程定义")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_publish')")
    public R<Object> unpublish(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        wfProcessService.unpublish(processKey);
        return R.ok("已取消发布");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "复制流程定义", module = LogModuleEnum.WORKFLOW)
    @PostMapping(value = "/copy")
    @Operation(summary = "复制流程定义")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_publish')")
    public R<Object> copy(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        wfProcessService.copyDefinition(processKey);
        return R.ok("已复制为新版本草稿");
    }

    @GetMapping(value = "/export")
    @Operation(summary = "导出引擎流程定义 JSON")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_publish')")
    public R<ExportProcessDefVO> export(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        ExportProcessDefVO vo = new ExportProcessDefVO();
        vo.setDefinitionJson(wfProcessService.exportDefinition(processKey));
        return R.ok(vo);
    }

    @GetMapping(value = "/designDefinitionId")
    @Operation(summary = "获取设计器可编辑的定义id（最新版本）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<DesignDefinitionIdVO> designDefinitionId(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        String designDefinitionId = wfProcessService.getDesignDefinitionId(processKey);
        DesignDefinitionIdVO designDefinitionIdVO = new DesignDefinitionIdVO();
        designDefinitionIdVO.setDesignDefinitionId(designDefinitionId);
        return R.ok(designDefinitionIdVO);
    }

    @GetMapping(value = "/designerDsl")
    @Operation(summary = "读取设计器可编辑的定义 JSON（最新版本）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<DesignerDslVO> designerDsl(@RequestParam("processKey") @NotBlank(message = "流程编码不能为空") String processKey) {
        String designerDsl = wfProcessService.getDesignerDsl(processKey);
        DesignerDslVO designerDslVO = new DesignerDslVO();
        designerDslVO.setDesignerDsl(designerDsl);
        return R.ok(designerDslVO);
    }

    @GetMapping(value = "/listenerOptions")
    @Operation(summary = "获取可选的流程监听器（实现 FlowListener 的 Bean）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<List<WfListenerOptionVO>> listenerOptions() {
        return R.ok(wfProcessService.getListenerOptions());
    }

    @GetMapping(value = "/roleUsers")
    @Operation(summary = "获取指定角色下的启用用户（设计器办理人级联下拉）")
    @Parameter(name = "roleCode", description = "角色编码", required = true, in = ParameterIn.QUERY)
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<List<WfUserOptionVO>> roleUsers(@RequestParam("roleCode") @NotBlank(message = "角色编码不能为空") String roleCode) {
        return R.ok(wfProcessService.getRoleUserOptions(roleCode));
    }

    @SysLock(name = "workflow")
    @SysLog(value = "保存设计器流程", module = LogModuleEnum.WORKFLOW)
    @PostMapping(value = "/designerSave")
    @Operation(summary = "保存设计器编辑的流程（生成新版本草稿）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_edit')")
    public R<Object> designerSave(@RequestBody @Valid ImportProcessDefDTO request) {
        wfProcessService.importDefinition(request);
        return R.ok("保存成功，请点击「发布」使新版本生效");
    }

    @SysLock(name = "workflow")
    @SysLog(value = "导入流程定义", module = LogModuleEnum.WORKFLOW)
    @PostMapping(value = "/import")
    @Operation(summary = "导入引擎流程定义 JSON（生成新版本，需再发布）")
    @PreAuthorize(value = "@cps.hasPermission('sys_workflow_process_publish')")
    public R<Object> importDef(@RequestBody @Valid ImportProcessDefDTO request) {
        wfProcessService.importDefinition(request);
        return R.ok("导入成功，请点击「发布」使新版本生效");
    }
}
