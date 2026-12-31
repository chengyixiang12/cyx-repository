import { PaginatedData } from '@/types/api';
import {
    HandleWorkflowDTO,
    StartWorkflowDTO,
    TransferWorkflowDTO,
    WfInstancesVO,
    GetMyInstancesDTO,
    GetWorkflowTasksDTO,
    WfTasksVO,
    WfTraceVO,
    WfUserOptionVO,
    WfRejectNodeVO
} from '@/types/workflow';
import { del, get, post } from '@/utils/http';

/**
 * 获取待办任务列表
 * @param data
 * @returns
 */
export async function getWorkflowTodosApi(data: GetWorkflowTasksDTO): Promise<PaginatedData<WfTasksVO>> {
    const res = await post<PaginatedData<WfTasksVO>>('/system/workflow/getTodos', data, { flag: true });
    return res.data;
}

/**
 * 获取已办任务列表
 * @param data
 * @returns
 */
export async function getWorkflowDonesApi(data: GetWorkflowTasksDTO): Promise<PaginatedData<WfTasksVO>> {
    const res = await post<PaginatedData<WfTasksVO>>('/system/workflow/getDones', data, { flag: true });
    return res.data;
}

/**
 * 获取我发起的流程列表
 * @param data
 * @returns
 */
export async function getMyWorkflowInstancesApi(data: GetMyInstancesDTO): Promise<PaginatedData<WfInstancesVO>> {
    const res = await post<PaginatedData<WfInstancesVO>>('/system/workflow/getMyInstances', data, { flag: true });
    return res.data;
}

/**
 * 流程跟踪
 * @param id 流程实例id
 * @returns
 */
export async function getWorkflowTraceApi(id: string): Promise<WfTraceVO> {
    const res = await get<WfTraceVO>('/system/workflow/getTrace', { flag: true, params: { id } });
    return res.data;
}

/**
 * 获取审批人下拉选项
 * @returns
 */
export async function getApproverOptionsApi(): Promise<WfUserOptionVO[]> {
    const res = await get<WfUserOptionVO[]>('/system/workflow/getApproverOptions', { flag: true });
    return res.data;
}

/**
 * 发起流程
 * @param data
 */
export async function startWorkflowApi(data: StartWorkflowDTO) {
    await post('/system/workflow/start', data, { flag: true });
}

/**
 * 删除我发起的流程（仅限运行中且无人审核）
 * @param id 流程实例id
 */
export async function deleteWorkflowInstanceApi(id: string) {
    await del('/system/workflow/delete', null, { flag: true, params: { id } });
}

/**
 * 通过任务
 * @param data
 */
export async function approveWorkflowApi(data: HandleWorkflowDTO) {
    await post('/system/workflow/approve', data, { flag: true });
}

/**
 * 驳回任务
 * @param data
 */
export async function rejectWorkflowApi(data: HandleWorkflowDTO) {
    await post('/system/workflow/reject', data, { flag: true });
}

/**
 * 获取某条待办可驳回的历史节点
 * @param taskId 当前待办任务id
 */
export async function getRejectNodesApi(taskId: string): Promise<WfRejectNodeVO[]> {
    const res = await get<WfRejectNodeVO[]>('/system/workflow/getRejectNodes', { flag: true, params: { taskId } });
    return res.data;
}

/**
 * 转办任务
 * @param data
 */
export async function transferWorkflowApi(data: TransferWorkflowDTO) {
    await post('/system/workflow/transfer', data, { flag: true });
}
