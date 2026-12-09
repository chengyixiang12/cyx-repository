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

/** 导出的引擎流程定义 JSON */
export interface ExportProcessDefVO {
    definitionJson: string;
}

/**
 * DSL 监听器配置项：挂在节点或连线的 listeners 上，
 * 引擎在对应事件点按 Spring Bean 名反射调用方法。
 */
export interface FlowListenerDef {
    /** 事件：node_enter / node_leave / edge_taken；留空取挂载位置默认值 */
    event?: string;
    /** Spring Bean 名 */
    bean: string;
    /** 方法名；留空时若 Bean 实现 FlowListener 则调 onEvent */
    method?: string;
    /** 异常是否跳过（默认 true，不阻断流程） */
    ignoreError?: boolean;
    /** 备注，仅设计器展示 */
    remark?: string;
}

/** 可选监听器 Bean */
export interface WfListenerOptionVO {
    name: string;
    description: string | null;
}
