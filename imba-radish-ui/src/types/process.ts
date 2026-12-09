import { PageRequest } from './api';

/** 流程目录列表请求 */
export interface GetProcessesDTO extends PageRequest {
    keyword: string;
    category: string | null;
    status: number | null;
}

/** 流程目录行（引擎字段为只读投影） */
export interface WfProcessVO {
    id: string;
    processKey: string;
    processName: string;
    category: string | null;
    icon: string | null;
    sortOrder: number;
    status: number;
    formPath: string | null;
    businessKeyRequired: string;
    assigneeMode: string;
    startPermission: string | null;
    description: string | null;
    remark: string | null;
    createTime: string | null;
    engineDefinitionId: string | null;
    engineVersion: string | null;
    enginePublishStatus: number | null;
    engineActivityStatus: number | null;
    engineNodeCount: number | null;
    runningInstanceCount: number;
    startable: boolean;
}

/** 新增流程目录 */
export interface SaveProcessDTO {
    processKey: string;
    processName: string;
    category?: string | null;
    icon?: string | null;
    sortOrder?: number | null;
    status?: number | null;
    formPath?: string | null;
    businessKeyRequired?: string | null;
    assigneeMode?: string | null;
    startPermission?: string | null;
    description?: string | null;
    remark?: string | null;
    createDefaultDefinition?: boolean | null;
}

/** 编辑流程目录；processKey 创建后不可修改，故不传 */
export interface EditProcessDTO {
    id: string;
    processName: string;
    category?: string | null;
    icon?: string | null;
    sortOrder?: number | null;
    status?: number | null;
    formPath?: string | null;
    businessKeyRequired?: string | null;
    assigneeMode?: string | null;
    startPermission?: string | null;
    description?: string | null;
    remark?: string | null;
}

/** 可发起流程选项 */
export interface WfProcessOptionVO {
    processKey: string;
    processName: string;
    category: string | null;
    icon: string | null;
    description: string | null;
    businessKeyRequired: string;
    assigneeMode: string;
    formPath: string | null;
}

/** 导入引擎定义 JSON */
export interface ImportProcessDefDTO {
    processKey: string;
    definitionJson: string;
}

export interface DesignDefinitionIdVO {
    designDefinitionId: string;
}

export interface DesignerDslVO {
    designerDsl: string;
}
