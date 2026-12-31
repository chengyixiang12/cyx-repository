import { PaginatedData } from '@/types/api';
import {
    GetProcessesDTO,
    WfProcessVO,
    WfProcessOptionVO,
    SaveProcessDTO,
    EditProcessDTO,
    ImportProcessDefDTO,
    DesignDefinitionIdVO,
    DesignerDslVO,
    ExportProcessDefVO,
    WfListenerOptionVO
} from '@/types/process';
import type { WfUserOptionVO } from '@/types/workflow';
import { get, post, put, del } from '@/utils/http';

/** 流程目录列表 */
export async function getProcessesApi(data: GetProcessesDTO): Promise<PaginatedData<WfProcessVO>> {
    const res = await post<PaginatedData<WfProcessVO>>('/system/workflow/process/getProcesses', data, { flag: true });
    return res.data;
}

/** 流程目录详情 */
export async function getProcessApi(id: string): Promise<WfProcessVO> {
    const res = await get<WfProcessVO>('/system/workflow/process/getProcess', { flag: true, params: { id } });
    return res.data;
}

/** 可发起流程下拉选项（替代 workflow_process 字典） */
export async function getProcessOptionsApi(): Promise<WfProcessOptionVO[]> {
    const res = await get<WfProcessOptionVO[]>('/system/workflow/process/getOptions', { flag: true });
    return res.data;
}

/** 新增流程 */
export async function saveProcessApi(data: SaveProcessDTO) {
    await post('/system/workflow/process', data, { flag: true });
}

/** 编辑流程 */
export async function editProcessApi(data: EditProcessDTO) {
    await put('/system/workflow/process', data, { flag: true });
}

/** 删除流程（仅删业务目录，引擎定义保留） */
export async function deleteProcessApi(id: string) {
    await del('/system/workflow/process', null, { flag: true, params: { id } });
}

/** 启用 / 停用 */
export async function toggleProcessStatusApi(id: string, status: number) {
    await put('/system/workflow/process/toggleStatus', null, { flag: true, params: { id, status } });
}

/** 发布最新版本定义 */
export async function publishProcessApi(processKey: string) {
    await post('/system/workflow/process/publish', null, { flag: true, params: { processKey } });
}

/** 取消发布 */
export async function unpublishProcessApi(processKey: string) {
    await post('/system/workflow/process/unpublish', null, { flag: true, params: { processKey } });
}

/** 复制定义为新版本草稿 */
export async function copyProcessApi(processKey: string) {
    await post('/system/workflow/process/copy', null, { flag: true, params: { processKey } });
}

/** 导出引擎定义 JSON */
export async function exportProcessDefApi(processKey: string): Promise<string> {
    const res = await get<ExportProcessDefVO>('/system/workflow/process/export', { flag: true, params: { processKey } });
    return res.data.definitionJson;
}

/** 导入引擎定义 JSON（生成新版本，需再点发布） */
export async function importProcessDefApi(data: ImportProcessDefDTO) {
    await post('/system/workflow/process/import', data, { flag: true });
}

/**
 * 设计器可编辑的定义 id（最新版本，含未发布草稿）。
 * 流程尚无定义时后端会自动按模板补一份，返回的 id 一定可用。
 */
export async function getDesignDefinitionIdApi(processKey: string): Promise<DesignDefinitionIdVO> {
    const res = await get<DesignDefinitionIdVO>('/system/workflow/process/designDefinitionId', {
        flag: true,
        params: { processKey }
    });
    return res.data;
}

/** 读取设计器可编辑的定义 JSON（最新版本草稿） */
export async function getDesignerDslApi(processKey: string): Promise<DesignerDslVO> {
    const res = await get<DesignerDslVO>('/system/workflow/process/designerDsl', {
        flag: true,
        params: { processKey }
    });
    return res.data;
}

/** 保存设计器编辑的流程（生成新版本草稿，需再点发布） */
export async function saveDesignerDslApi(data: ImportProcessDefDTO) {
    await post('/system/workflow/process/designerSave', data, { flag: true });
}

/** 可选监听器 Bean（实现 FlowListener 的 Spring Bean） */
export async function getListenerOptionsApi(): Promise<WfListenerOptionVO[]> {
    const res = await get<WfListenerOptionVO[]>('/system/workflow/process/listenerOptions', { flag: true });
    return res.data;
}

/** 指定角色下的启用用户：设计器办理人级联下拉使用 */
export async function getRoleUserOptionsApi(roleCode: string): Promise<WfUserOptionVO[]> {
    const res = await get<WfUserOptionVO[]>('/system/workflow/process/roleUsers', {
        flag: true,
        params: { roleCode }
    });
    return res.data;
}
