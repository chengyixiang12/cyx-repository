export interface GetDictTypesDTO {
    pageNum: number;
    pageSize: number;
    keyword: string;
    status: number | null;
}

export interface DictTypesVO {
    id: string;
    dictName: string;
    dictType: string;
    status: number;
    sortOrder: number;
}

export interface DictTypeVO {
    id: string;
    dictName: string;
    dictType: string;
    status: number;
    remark: string;
    sortOrder: number | null;
}

export interface SaveDictTypeDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null;
    sortOrder: number | null;
    dictName: string;
    dictType: string;
    status: number;
    remark: string;
}