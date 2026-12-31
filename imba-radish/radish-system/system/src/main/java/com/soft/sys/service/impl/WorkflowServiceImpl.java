package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysUser;
import com.soft.sys.entity.WfEngineRuntime;
import com.soft.sys.entity.WfInstance;
import com.soft.sys.entity.WfRecord;
import com.soft.sys.entity.WfTask;
import com.soft.common.enums.WorkflowInstanceStatusEnum;
import com.soft.common.enums.WorkflowRecordActionEnum;
import com.soft.common.enums.WorkflowTaskActionEnum;
import com.soft.common.enums.WorkflowTaskStatusEnum;
import com.soft.sys.event.WorkflowEventPublisher;
import com.soft.sys.mapper.WfEngineRuntimeMapper;
import com.soft.sys.mapper.WfInstanceMapper;
import com.soft.sys.mapper.WfRecordMapper;
import com.soft.sys.mapper.WfTaskMapper;
import com.soft.sys.model.dto.UserDTO;
import com.soft.sys.model.dto.WorkflowEventDTO;
import com.soft.sys.model.request.GetMyInstancesDTO;
import com.soft.sys.model.request.GetWorkflowTasksDTO;
import com.soft.sys.model.request.HandleWorkflowDTO;
import com.soft.sys.model.request.StartWorkflowDTO;
import com.soft.sys.model.request.TransferWorkflowDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.WfInstancesVO;
import com.soft.sys.model.vo.WfRecordsVO;
import com.soft.sys.model.vo.WfRejectNodeVO;
import com.soft.sys.model.vo.WfTasksVO;
import com.soft.sys.model.vo.WfTraceVO;
import com.soft.sys.model.vo.WfUserOptionVO;
import com.soft.sys.service.SysUsersService;
import com.soft.sys.service.WorkflowService;
import com.soft.security.util.SecurityUtil;
import com.soft.sys.workflow.WorkflowEngine;
import com.soft.sys.workflow.WorkflowEngine.MultiApproveConfig;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
* @author cyx
* @description 工作流门面服务实现：编排实例/任务/留痕三张框架表，
* 流程推进委托给可插拔的 {@link WorkflowEngine}，并通过 Spring Event 桥接通知
* @createDate 2026-11-19 11:30:00
*/
@Service
@RequiredArgsConstructor
public class WorkflowServiceImpl implements WorkflowService {

    private final WfInstanceMapper wfInstanceMapper;

    private final WfTaskMapper wfTaskMapper;

    private final WfRecordMapper wfRecordMapper;

    private final WfEngineRuntimeMapper wfEngineRuntimeMapper;

    private final WorkflowEngine workflowEngine;

    private final WorkflowEventPublisher workflowEventPublisher;

    private final SysUsersService sysUsersService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long start(StartWorkflowDTO request) {
        UserDTO currentUser = SecurityUtil.getUserInfo();

        WfInstance instance = new WfInstance();
        instance.setProcessKey(request.getProcessKey());
        instance.setProcessName(request.getProcessName());
        instance.setBusinessKey(request.getBusinessKey());
        instance.setTitle(StringUtils.defaultIfBlank(request.getTitle(), request.getProcessName()));
        instance.setStatus(WorkflowInstanceStatusEnum.RUNNING.getCode());
        instance.setEngine(workflowEngine.getName());
        wfInstanceMapper.insert(instance);

        WorkflowEngine.Resolution firstResolution = workflowEngine.resolveFirstTasks(instance);
        List<WorkflowEngine.NextTask> firstTasks = firstResolution.getTasks();
        String currentNode = null;
        LocalDateTime batchTime = LocalDateTime.now();
        for (WorkflowEngine.NextTask nextTask : firstTasks) {
            WfTask task = insertTask(instance, nextTask, batchTime);
            currentNode = task.getTaskName();
        }

        if (firstResolution.isFinished()) {
            // 引擎判定无需审批，直接完成
            finishInstance(instance, WorkflowInstanceStatusEnum.FINISHED);
        } else if (!firstTasks.isEmpty()) {
            instance.setCurrentNode(currentNode);
            wfInstanceMapper.updateById(instance);
        }

        saveRecord(instance.getId(), "发起", currentUser.getId(), WorkflowRecordActionEnum.START, request.getComment());

        String subject = StringUtils.defaultIfBlank(instance.getTitle(), instance.getProcessName());
        for (WorkflowEngine.NextTask nextTask : firstTasks) {
            publishNotify(nextTask.getAssigneeId(), currentUser.getId(), "您有一条新的待办任务",
                    currentUser.getNickname() + " 发起的「" + subject + "」待您审批",
                    instance.getId(), null);
        }
        return instance.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteInstance(Long instanceId) {
        UserDTO currentUser = SecurityUtil.getUserInfo();
        WfInstance instance = wfInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new GlobalException("流程不存在");
        }
        // 仅发起人本人可删除
        if (!currentUser.getId().equals(instance.getCreateBy())) {
            throw new GlobalException("只有发起人可以删除该流程");
        }
        // 仅运行中的流程可删除
        if (!WorkflowInstanceStatusEnum.RUNNING.getCode().equals(instance.getStatus())) {
            throw new GlobalException("只能删除运行中的流程");
        }
        // 一旦有人审核（存在已办任务）则不可删除
        Long handledCount = wfTaskMapper.selectCount(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instanceId)
                .eq(WfTask::getStatus, WorkflowTaskStatusEnum.DONE.getCode()));
        if (handledCount != null && handledCount > 0) {
            throw new GlobalException("流程已有人审核，不能删除");
        }

        // 级联清理：任务、留痕、引擎运行时、实例
        wfTaskMapper.delete(Wrappers.lambdaQuery(WfTask.class).eq(WfTask::getInstanceId, instanceId));
        wfRecordMapper.delete(Wrappers.lambdaQuery(WfRecord.class).eq(WfRecord::getInstanceId, instanceId));
        wfEngineRuntimeMapper.delete(Wrappers.lambdaQuery(WfEngineRuntime.class)
                .eq(WfEngineRuntime::getInstanceId, instanceId));
        wfInstanceMapper.deleteById(instanceId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void approve(HandleWorkflowDTO request) {
        UserDTO currentUser = SecurityUtil.getUserInfo();
        WfTask task = getValidTodoTask(request.getTaskId(), currentUser.getId());
        WfInstance instance = getRunningInstance(task.getInstanceId());

        task.setStatus(WorkflowTaskStatusEnum.DONE.getCode());
        task.setAction(WorkflowTaskActionEnum.APPROVE.getCode());
        task.setComment(request.getComment());
        task.setHandleTime(LocalDateTime.now());
        wfTaskMapper.updateById(task);

        saveRecord(instance.getId(), task.getTaskName(), currentUser.getId(), WorkflowRecordActionEnum.APPROVE, request.getComment());

        String subject = StringUtils.defaultIfBlank(instance.getTitle(), instance.getProcessName());

        // 多人办理节点：会签按比例达标才推进；或签任一人通过即推进并作废其余待办。
        MultiApproveConfig multiApprove = workflowEngine.getMultiApproveConfig(instance, task.getTaskKey());
        if (multiApprove != null && multiApprove.isCountersign()) {
            int[] progress = countersignProgress(instance, task);
            int done = progress[0];
            int total = progress[1];
            if (done * 100 < total * multiApprove.getApproveRatio()) {
                // 未达到通过比例：实例保持运行，更新当前节点提示后等待其他人，不推进
                instance.setCurrentNode(task.getTaskName() + "（会签 " + done + "/" + total + "）");
                wfInstanceMapper.updateById(instance);
                return;
            }
            // 达标：作废同节点其余待办，避免重复审批后再次推进
            cancelPeerTodos(instance, task, "会签已按比例通过，任务自动关闭");
        } else if (multiApprove != null && multiApprove.isOrSign()) {
            // 或签：任一人通过即作废同节点其余待办，流程继续往下推进
            cancelPeerTodos(instance, task, "或签已由他人通过，任务自动关闭");
        }

        WorkflowEngine.Resolution resolution = workflowEngine.resolveNextTasks(
                instance, task, WorkflowTaskActionEnum.APPROVE, null);
        List<WorkflowEngine.NextTask> nextTasks = resolution.getTasks();
        if (resolution.isFinished()) {
            finishInstance(instance, WorkflowInstanceStatusEnum.FINISHED);
            publishNotify(instance.getCreateBy(), currentUser.getId(), "您发起的流程已完成",
                    "「" + subject + "」已全部审批通过", instance.getId(), null);
            return;
        }
        if (nextTasks.isEmpty()) {
            // 并行分支尚未全部到达汇聚点：实例保持运行，等其它分支办理完再继续
            return;
        }

        StringBuilder currentNode = new StringBuilder();
        LocalDateTime batchTime = LocalDateTime.now();
        for (WorkflowEngine.NextTask nextTask : nextTasks) {
            WfTask newTask = insertTask(instance, nextTask, batchTime);
            if (!currentNode.isEmpty()) {
                currentNode.append(",");
            }
            currentNode.append(newTask.getTaskName());
            publishNotify(nextTask.getAssigneeId(), currentUser.getId(), "您有一条新的待办任务",
                    currentUser.getNickname() + " 通过了「" + subject + "」的 " + task.getTaskName() + "，待您继续审批",
                    instance.getId(), newTask.getId());
        }
        instance.setCurrentNode(currentNode.toString());
        wfInstanceMapper.updateById(instance);
    }

    /**
     * 统计会签节点当前轮次的通过进度。
     *
     * @return int[0] 已通过人数（含本次），int[1] 本轮总办理人数
     */
    private int[] countersignProgress(WfInstance instance, WfTask handledTask) {
        List<WfTask> peers = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getTaskKey, handledTask.getTaskKey())
                .eq(WfTask::getArriveTime, handledTask.getArriveTime()));
        int done = (int) peers.stream()
                .filter(t -> WorkflowTaskStatusEnum.DONE.getCode().equals(t.getStatus())
                        && WorkflowTaskActionEnum.APPROVE.getCode().equals(t.getAction()))
                .count();
        return new int[]{done, peers.size()};
    }

    /** 会签达标 / 或签通过后作废同节点本轮剩余待办 */
    private void cancelPeerTodos(WfInstance instance, WfTask handledTask, String comment) {
        List<WfTask> peers = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instance.getId())
                .eq(WfTask::getTaskKey, handledTask.getTaskKey())
                .eq(WfTask::getArriveTime, handledTask.getArriveTime())
                .eq(WfTask::getStatus, WorkflowTaskStatusEnum.TODO.getCode())
                .ne(WfTask::getId, handledTask.getId()));
        for (WfTask peer : peers) {
            peer.setStatus(WorkflowTaskStatusEnum.CANCELLED.getCode());
            peer.setHandleTime(LocalDateTime.now());
            peer.setComment(comment);
            wfTaskMapper.updateById(peer);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void reject(HandleWorkflowDTO request) {
        UserDTO currentUser = SecurityUtil.getUserInfo();
        WfTask task = getValidTodoTask(request.getTaskId(), currentUser.getId());
        WfInstance instance = getRunningInstance(task.getInstanceId());

        task.setStatus(WorkflowTaskStatusEnum.DONE.getCode());
        task.setAction(WorkflowTaskActionEnum.REJECT.getCode());
        task.setComment(request.getComment());
        task.setHandleTime(LocalDateTime.now());
        wfTaskMapper.updateById(task);

        saveRecord(instance.getId(), task.getTaskName(), currentUser.getId(), WorkflowRecordActionEnum.REJECT, request.getComment());

        WorkflowEngine.Resolution resolution = workflowEngine.resolveNextTasks(
                instance, task, WorkflowTaskActionEnum.REJECT, request.getTargetNodeKey());
        String subject = StringUtils.defaultIfBlank(instance.getTitle(), instance.getProcessName());
        if (resolution.isFinished()) {
            // 已是首个审批节点或引擎判定无路可退：终止流程，回到发起人
            cancelOtherTodos(instance.getId(), task.getId());
            finishInstance(instance, WorkflowInstanceStatusEnum.TERMINATED);
            publishNotify(instance.getCreateBy(), currentUser.getId(), "您发起的流程已被驳回",
                    "「" + subject + "」被 " + currentUser.getNickname() + " 驳回", instance.getId(), null);
            return;
        }

        // 并行分支的兄弟待办随驳回一起作废，避免驳回后仍有人收到已失效的任务
        cancelOtherTodos(instance.getId(), task.getId());

        StringBuilder currentNode = new StringBuilder();
        LocalDateTime batchTime = LocalDateTime.now();
        for (WorkflowEngine.NextTask nextTask : resolution.getTasks()) {
            WfTask backTask = insertTask(instance, nextTask, batchTime);
            if (!currentNode.isEmpty()) {
                currentNode.append(",");
            }
            currentNode.append(backTask.getTaskName());
            publishNotify(backTask.getAssigneeId(), currentUser.getId(), "有一条任务被退回",
                    currentUser.getNickname() + " 驳回了「" + subject + "」的 " + task.getTaskName()
                            + "，请重新处理 " + backTask.getTaskName(), instance.getId(), backTask.getId());
        }
        instance.setCurrentNode(currentNode.isEmpty() ? task.getTaskName() : currentNode.toString());
        wfInstanceMapper.updateById(instance);

        if (instance.getCreateBy() != null && !instance.getCreateBy().equals(currentUser.getId())) {
            publishNotify(instance.getCreateBy(), currentUser.getId(), "您发起的流程被驳回重走",
                    "「" + subject + "」的 " + task.getTaskName() + " 被驳回，流程已退回 "
                            + instance.getCurrentNode(), instance.getId(), null);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void transfer(TransferWorkflowDTO request) {
        UserDTO currentUser = SecurityUtil.getUserInfo();
        WfTask task = getValidTodoTask(request.getTaskId(), currentUser.getId());
        WfInstance instance = getRunningInstance(task.getInstanceId());

        if (request.getTargetUserId().equals(currentUser.getId())) {
            throw new GlobalException("转办目标不能是自己");
        }
        SysUser targetUser = sysUsersService.getById(request.getTargetUserId());
        if (targetUser == null) {
            throw new GlobalException("转办目标用户不存在");
        }

        // 原任务以转办动作办结，同节点生成新待办
        task.setStatus(WorkflowTaskStatusEnum.DONE.getCode());
        task.setAction(WorkflowTaskActionEnum.TRANSFER.getCode());
        task.setComment(request.getComment());
        task.setHandleTime(LocalDateTime.now());
        wfTaskMapper.updateById(task);

        String transferComment = StringUtils.isBlank(request.getComment())
                ? "转办给 " + targetUser.getNickname()
                : request.getComment() + "；转办给 " + targetUser.getNickname();
        saveRecord(instance.getId(), task.getTaskName(), currentUser.getId(), WorkflowRecordActionEnum.TRANSFER, transferComment);

        WorkflowEngine.NextTask nextTask = new WorkflowEngine.NextTask();
        nextTask.setNodeOrder(task.getNodeOrder());
        nextTask.setTaskKey(task.getTaskKey());
        nextTask.setTaskName(task.getTaskName());
        nextTask.setAssigneeId(request.getTargetUserId());
        WfTask newTask = insertTask(instance, nextTask);

        String subject = StringUtils.defaultIfBlank(instance.getTitle(), instance.getProcessName());
        publishNotify(request.getTargetUserId(), currentUser.getId(), "您有一条转办任务",
                currentUser.getNickname() + " 将「" + subject + "」的 " + task.getTaskName() + " 转办给您",
                instance.getId(), newTask.getId());
    }

    @Override
    public PageVO<WfTasksVO> getTodos(GetWorkflowTasksDTO request) {
        Long userId = SecurityUtil.getUserInfo().getId();
        IPage<WfTasksVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = wfTaskMapper.getTodos(page, request, userId);
        PageVO<WfTasksVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public PageVO<WfTasksVO> getDones(GetWorkflowTasksDTO request) {
        Long userId = SecurityUtil.getUserInfo().getId();
        IPage<WfTasksVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = wfTaskMapper.getDones(page, request, userId);
        PageVO<WfTasksVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public PageVO<WfInstancesVO> getMyInstances(GetMyInstancesDTO request) {
        Long userId = SecurityUtil.getUserInfo().getId();
        IPage<WfInstancesVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = wfInstanceMapper.getMyInstances(page, request, userId);
        PageVO<WfInstancesVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public WfTraceVO getTrace(Long instanceId) {
        Long userId = SecurityUtil.getUserInfo().getId();
        WfInstance instance = wfInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new GlobalException("流程不存在");
        }

        // 发起人、参与者或管理员可查看
        boolean allowed = (instance.getCreateBy() != null && instance.getCreateBy().equals(userId))
                || SecurityUtil.isAdmin()
                || wfTaskMapper.exists(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instanceId)
                .eq(WfTask::getAssigneeId, userId));
        if (!allowed) {
            throw new GlobalException("无权查看该流程");
        }

        WfTraceVO traceVo = new WfTraceVO();
        traceVo.setId(String.valueOf(instance.getId()));
        traceVo.setProcessKey(instance.getProcessKey());
        traceVo.setProcessName(instance.getProcessName());
        traceVo.setTitle(instance.getTitle());
        traceVo.setBusinessKey(instance.getBusinessKey());
        traceVo.setStatus(instance.getStatus());
        traceVo.setCurrentNode(instance.getCurrentNode());
        traceVo.setEngine(instance.getEngine());
        traceVo.setCreateTime(instance.getCreateTime());
        traceVo.setEndTime(instance.getEndTime());

        // 收集涉及的用户id，一次性批量取昵称
        List<WfTask> tasks = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instanceId)
                .orderByAsc(WfTask::getNodeOrder)
                .orderByAsc(WfTask::getArriveTime));
        List<WfRecord> records = wfRecordMapper.selectList(Wrappers.lambdaQuery(WfRecord.class)
                .eq(WfRecord::getInstanceId, instanceId)
                .orderByAsc(WfRecord::getOperateTime));
        Map<Long, String> nicknameMap = getNicknameMap(instance, tasks, records);

        traceVo.setStartUserNickname(nicknameMap.get(instance.getCreateBy()));
        List<WfTasksVO> taskVos = new ArrayList<>();
        for (WfTask task : tasks) {
            WfTasksVO taskVo = new WfTasksVO();
            taskVo.setId(String.valueOf(task.getId()));
            taskVo.setInstanceId(String.valueOf(task.getInstanceId()));
            taskVo.setProcessKey(instance.getProcessKey());
            taskVo.setProcessName(instance.getProcessName());
            taskVo.setTitle(instance.getTitle());
            taskVo.setBusinessKey(instance.getBusinessKey());
            taskVo.setCurrentNode(instance.getCurrentNode());
            taskVo.setTaskName(task.getTaskName());
            taskVo.setStatus(task.getStatus());
            taskVo.setArriveTime(task.getArriveTime());
            taskVo.setHandleTime(task.getHandleTime());
            taskVo.setAction(task.getAction());
            taskVo.setComment(task.getComment());
            taskVo.setStartUserNickname(nicknameMap.get(instance.getCreateBy()));
            taskVo.setAssigneeNickname(nicknameMap.get(task.getAssigneeId()));
            taskVos.add(taskVo);
        }
        traceVo.setTasks(taskVos);

        List<WfRecordsVO> recordVos = new ArrayList<>();
        for (WfRecord record : records) {
            WfRecordsVO recordVo = new WfRecordsVO();
            recordVo.setNodeName(record.getNodeName());
            recordVo.setOperatorNickname(record.getOperatorId() == null ? "系统" : nicknameMap.get(record.getOperatorId()));
            recordVo.setAction(record.getAction());
            recordVo.setComment(record.getComment());
            recordVo.setOperateTime(record.getOperateTime());
            recordVos.add(recordVo);
        }
        traceVo.setRecords(recordVos);
        return traceVo;
    }

    @Override
    public List<WfUserOptionVO> getApproverOptions() {
        return sysUsersService.lambdaQuery()
                .eq(SysUser::getEnabled, true)
                .list()
                .stream()
                .map(user -> {
                    WfUserOptionVO optionVo = new WfUserOptionVO();
                    optionVo.setId(String.valueOf(user.getId()));
                    optionVo.setNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
                    return optionVo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<WfRejectNodeVO> getRejectNodes(Long taskId) {
        Long userId = SecurityUtil.getUserInfo().getId();
        WfTask current = getValidTodoTask(taskId, userId);
        List<WfTask> done = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, current.getInstanceId())
                .eq(WfTask::getStatus, WorkflowTaskStatusEnum.DONE.getCode())
                .orderByAsc(WfTask::getNodeOrder)
                .orderByAsc(WfTask::getId));
        // 同一节点被多次经过（驳回重走）只保留最早一次，保持与流程走向一致的顺序
        Map<String, String> nodes = new LinkedHashMap<>();
        for (WfTask task : done) {
            if (task.getTaskKey() == null || task.getTaskKey().equals(current.getTaskKey())) {
                continue;
            }
            nodes.putIfAbsent(task.getTaskKey(), task.getTaskName());
        }
        return nodes.entrySet().stream()
                .map(entry -> {
                    WfRejectNodeVO nodeVo = new WfRejectNodeVO();
                    nodeVo.setNodeKey(entry.getKey());
                    nodeVo.setNodeName(entry.getValue());
                    return nodeVo;
                })
                .collect(Collectors.toList());
    }

    /**
     * 取有效待办任务并校验归属
     */
    private WfTask getValidTodoTask(Long taskId, Long userId) {
        WfTask task = wfTaskMapper.selectById(taskId);
        if (task == null) {
            throw new GlobalException("任务不存在");
        }
        if (!WorkflowTaskStatusEnum.TODO.getCode().equals(task.getStatus())) {
            throw new GlobalException("该任务已办理");
        }
        if (!task.getAssigneeId().equals(userId)) {
            throw new GlobalException("无权办理该任务");
        }
        return task;
    }

    /**
     * 取运行中的流程实例
     */
    private WfInstance getRunningInstance(Long instanceId) {
        WfInstance instance = wfInstanceMapper.selectById(instanceId);
        if (instance == null) {
            throw new GlobalException("流程实例不存在");
        }
        if (!WorkflowInstanceStatusEnum.RUNNING.getCode().equals(instance.getStatus())) {
            throw new GlobalException("该流程已结束");
        }
        return instance;
    }

    /**
     * 按引擎产出插入待办任务
     *
     * <p>引擎在驳回场景可能拿不到目标节点的办理人（节点未配置 assignee），
     * 此时按该节点历史上最近一次的办理人补齐，再兜底到发起人。</p>
     */
    private WfTask insertTask(WfInstance instance, WorkflowEngine.NextTask nextTask) {
        return insertTask(instance, nextTask, LocalDateTime.now());
    }

    /**
     * 同一批派发的任务共享一个到达时间，作为会签"当前轮次"的分组标识。
     * 节点被驳回后重走会生成新的一批，凭借 arrive_time 区分，避免把历史已通过任务算进当前轮次。
     */
    private WfTask insertTask(WfInstance instance, WorkflowEngine.NextTask nextTask, LocalDateTime arriveTime) {
        WfTask task = new WfTask();
        task.setInstanceId(instance.getId());
        task.setNodeOrder(nextTask.getNodeOrder());
        task.setTaskKey(nextTask.getTaskKey());
        task.setTaskName(nextTask.getTaskName());
        task.setAssigneeId(nextTask.getAssigneeId() == null
                ? resolveHistoryAssignee(instance, nextTask.getTaskKey())
                : nextTask.getAssigneeId());
        task.setStatus(WorkflowTaskStatusEnum.TODO.getCode());
        task.setArriveTime(arriveTime);
        wfTaskMapper.insert(task);
        return task;
    }

    /**
     * 该节点历史上最近一次已办任务的办理人；没有历史则回退到发起人
     */
    private Long resolveHistoryAssignee(WfInstance instance, String taskKey) {
        if (taskKey != null) {
            List<WfTask> history = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                    .eq(WfTask::getInstanceId, instance.getId())
                    .eq(WfTask::getTaskKey, taskKey)
                    .eq(WfTask::getStatus, WorkflowTaskStatusEnum.DONE.getCode())
                    .isNotNull(WfTask::getAssigneeId)
                    .orderByDesc(WfTask::getHandleTime)
                    .orderByDesc(WfTask::getId)
                    .last("LIMIT 1"));
            if (!history.isEmpty()) {
                return history.get(0).getAssigneeId();
            }
        }
        return instance.getCreateBy();
    }

    /**
     * 作废同实例下其它待办（并行分支的兄弟任务随驳回一起失效）
     */
    private void cancelOtherTodos(Long instanceId, Long keepTaskId) {
        List<WfTask> todos = wfTaskMapper.selectList(Wrappers.lambdaQuery(WfTask.class)
                .eq(WfTask::getInstanceId, instanceId)
                .eq(WfTask::getStatus, WorkflowTaskStatusEnum.TODO.getCode())
                .ne(WfTask::getId, keepTaskId));
        for (WfTask todo : todos) {
            todo.setStatus(WorkflowTaskStatusEnum.CANCELLED.getCode());
            todo.setHandleTime(LocalDateTime.now());
            todo.setComment("流程驳回，任务自动作废");
            wfTaskMapper.updateById(todo);
        }
    }

    /**
     * 结束流程实例并落系统留痕
     */
    private void finishInstance(WfInstance instance, WorkflowInstanceStatusEnum status) {
        instance.setStatus(status.getCode());
        instance.setEndTime(LocalDateTime.now());
        wfInstanceMapper.updateById(instance);
        saveRecord(instance.getId(), status == WorkflowInstanceStatusEnum.FINISHED ? "流程结束" : "流程终止",
                null, status == WorkflowInstanceStatusEnum.FINISHED ? WorkflowRecordActionEnum.FINISH : WorkflowRecordActionEnum.TERMINATE, null);
    }

    /**
     * 落审批留痕
     */
    private void saveRecord(Long instanceId, String nodeName, Long operatorId, WorkflowRecordActionEnum action, String comment) {
        WfRecord record = new WfRecord();
        record.setInstanceId(instanceId);
        record.setNodeName(nodeName);
        record.setOperatorId(operatorId);
        record.setAction(action.getCode());
        record.setComment(comment);
        record.setOperateTime(LocalDateTime.now());
        wfRecordMapper.insert(record);
    }

    /**
     * 发布工作流通知事件（自己操作不通知自己）
     */
    private void publishNotify(Long receiverId, Long operatorId, String title, String detail, Long instanceId, Long taskId) {
        if (receiverId == null || receiverId.equals(operatorId)) {
            return;
        }
        WorkflowEventDTO event = new WorkflowEventDTO();
        event.setReceiverId(receiverId);
        event.setTitle(title);
        event.setDetail(detail);
        event.setInstanceId(instanceId);
        event.setTaskId(taskId);
        workflowEventPublisher.send(event);
    }

    /**
     * 批量解析用户昵称
     */
    private Map<Long, String> getNicknameMap(WfInstance instance, List<WfTask> tasks, List<WfRecord> records) {
        List<Long> userIds = new ArrayList<>();
        if (instance.getCreateBy() != null) {
            userIds.add(instance.getCreateBy());
        }
        tasks.forEach(task -> userIds.add(task.getAssigneeId()));
        records.forEach(record -> {
            if (record.getOperatorId() != null) {
                userIds.add(record.getOperatorId());
            }
        });
        List<Long> distinctIds = userIds.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (distinctIds.isEmpty()) {
            return new HashMap<>();
        }
        return sysUsersService.listByIds(distinctIds).stream()
                .collect(Collectors.toMap(SysUser::getId, user -> StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()), (a, b) -> a));
    }
}
