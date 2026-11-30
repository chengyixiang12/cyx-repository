export interface DeptTreeVO {
    id: string,
    code: string,
    name: string,
    parentId: string | null,
    children: DeptTreeVO[]
}

/** 树形表格展示用：在后端树节点上补一个前端计算的层级（从 1 开始） */
export interface DeptTreeNode extends DeptTreeVO {
    _level?: number;
    children: DeptTreeNode[];
}

export interface GetDeptsDTO {
    keyword: string;
    parent: string | null;
    pageNum: number;
    pageSize: number;
}

export interface GetDeptsVO {
    id: string;
    code: string;
    name: string;
    parentCode: string;
    parentName: string;
    level: number;
}

export interface SaveDeptDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null;
    sortOrder: number;
    code: string;
    name: string;
    parentId: string | null;
}

export interface DeptVO {
    id: string | null;
    sortOrder: number | null;
    code: string;
    name: string;
    parentId: string | null;
}

/** 前端下载辅助类型（非后端 VO）：export 接口拿 blob + 文件名 */
export interface ExportDeptFile {
    blob: Blob;
    filename: string;
}