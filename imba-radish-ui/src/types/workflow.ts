import { PageRequest } from './api';

/**
 * 待办/已办任务列表请求
 */
export interface GetWorkflowTasksDTO extends PageRequest {
    keyword: string;
    /** 办理开始时间（已办任务，格式 yyyy-MM-dd HH:mm:ss） */
    handleStartTime?: string | null;
    /** 办理结束时间（已办任务，格式 yyyy-MM-dd HH:mm:ss） */
    handleEndTime?: string | null;
}

/**
 * 我发起的流程列表请求
 */
export interface GetMyInstancesDTO extends PageRequest {
    keyword: string;
    status: number | null;
    /** 发起开始时间（格式 yyyy-MM-dd HH:mm:ss） */
    createStartTime?: string | null;
    /** 发起结束时间（格式 yyyy-MM-dd HH:mm:ss） */
    createEndTime?: string | null;
}

/**
 * 待办/已办任务行
 */
export interface WfTasksVO {
    id: string;
    instanceId: string;
    processKey: string;
    processName: string;
    title: string;
    businessKey: string;
    currentNode: string;
    taskName: string;
    /** 任务状态；1：待办；2：已办；3：已取消 */
    status: number | null;
    arriveTime: string;
    handleTime: string;
    action: number | null;
    comment: string;
    startUserNickname: string;
    assigneeNickname: string;
}

/**
 * 我发起的流程行
 */
export interface WfInstancesVO {
    id: string;
    processKey: string;
    processName: string;
    title: string;
    businessKey: string;
    status: number;
    currentNode: string;
    currentAssigneeNickname: string;
    createTime: string;
    endTime: string;
    /** 是否可删除；1：运行中且无人审核；0：不可删除 */
    canDelete: number;
}

/**
 * 审批留痕行
 */
export interface WfRecordsVO {
    nodeName: string;
    operatorNickname: string;
    action: string;
    comment: string;
    operateTime: string;
}

/**
 * 流程跟踪详情
 */
export interface WfTraceVO {
    id: string;
    processKey: string;
    processName: string;
    title: string;
    businessKey: string;
    status: number;
    currentNode: string;
    engine: string;
    startUserNickname: string;
    createTime: string;
    endTime: string;
    tasks: WfTasksVO[];
    records: WfRecordsVO[];
}

/**
 * 发起流程请求
 */
export interface StartWorkflowDTO {
    processKey: string;
    processName: string;
    businessKey?: string;
    title?: string;
    comment?: string;
}

/**
 * 办理任务请求（通过/驳回）
 */
export interface HandleWorkflowDTO {
    taskId: string;
    comment?: string;
    /** 驳回目标节点；为空表示退回上一个已办任务节点 */
    targetNodeKey?: string;
}

/**
 * 可驳回节点选项
 */
export interface WfRejectNodeVO {
    nodeKey: string;
    nodeName: string;
}

/**
 * 转办任务请求
 */
export interface TransferWorkflowDTO {
    taskId: string;
    targetUserId: string;
    comment?: string;
}

/**
 * 审批人下拉选项
 */
export interface WfUserOptionVO {
    id: string;
    nickname: string;
}
