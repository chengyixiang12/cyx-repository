package com.soft.workflow.service;

import com.soft.workflow.model.request.GetMyInstancesDTO;
import com.soft.workflow.model.request.GetWorkflowTasksDTO;
import com.soft.workflow.model.request.HandleWorkflowDTO;
import com.soft.workflow.model.request.StartWorkflowDTO;
import com.soft.workflow.model.request.TransferWorkflowDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.workflow.model.vo.WfInstancesVO;
import com.soft.workflow.model.vo.WfRejectNodeVO;
import com.soft.workflow.model.vo.WfTasksVO;
import com.soft.workflow.model.vo.WfTraceVO;
import com.soft.workflow.model.vo.WfUserOptionVO;

import java.util.List;

/**
* @author cyx
* @description 工作流门面服务：业务层与页面只依赖本接口，不感知具体引擎
* @createDate 2026-11-19 11:30:00
*/
public interface WorkflowService {

    /**
     * 发起流程
     *
     * @param request 发起参数
     * @return 流程实例id
     */
    Long start(StartWorkflowDTO request);

    /**
     * 删除自己发起的流程：仅运行中且无人审核过（无任何已办任务）时允许，级联清理实例、任务、留痕、运行时数据
     *
     * @param instanceId 流程实例id
     */
    void deleteInstance(Long instanceId);

    /**
     * 通过任务
     */
    void approve(HandleWorkflowDTO request);

    /**
     * 驳回任务：可指定退回节点，未指定则退回上一个已办任务节点
     */
    void reject(HandleWorkflowDTO request);

    /**
     * 转办任务
     */
    void transfer(TransferWorkflowDTO request);

    /**
     * 获取当前登录用户的待办任务
     */
    PageVO<WfTasksVO> getTodos(GetWorkflowTasksDTO request);

    /**
     * 获取当前登录用户的已办任务
     */
    PageVO<WfTasksVO> getDones(GetWorkflowTasksDTO request);

    /**
     * 获取当前登录用户发起的流程
     */
    PageVO<WfInstancesVO> getMyInstances(GetMyInstancesDTO request);

    /**
     * 流程跟踪（实例 + 任务 + 审批留痕）
     */
    WfTraceVO getTrace(Long instanceId);

    /**
     * 获取审批人下拉选项（启用用户）
     */
    List<WfUserOptionVO> getApproverOptions();

    /**
     * 获取某条待办可驳回的历史节点（本实例已办理过的任务节点，不含当前节点）
     */
    List<WfRejectNodeVO> getRejectNodes(Long taskId);
}
