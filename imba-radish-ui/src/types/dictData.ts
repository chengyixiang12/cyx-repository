export interface DictDatasDTO {
    pageNum: number;
    pageSize: number;
    dictTypeId: string | null;
    keyword: string;
    status: number | null;
}

export interface DictDatasVO {
    id: string;
    label: string;
    value: number;
    isDefault: number;
    status: number;
    sortOrder: number;
}

export interface SaveDictDataDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null;
    sortOrder: number | null;
    label: string;
    value: string;
    dictTypeId: string | null;
    cssClass: string;
    listClass: string;
    isDefault: number;
    status: number;
    remark: string;
}

export interface DictDataVO {
    id: string;
    label: string;
    value: string;
    isDefault: number;
    status: number;
    cssClass: string;
    dictTypeId: string;
    listClass: string;
    remark: string;
    sortOrder: number | null;
}