export interface GetAllPermissionVO {
    id: string,
    name: string
}

export interface GetAssignPerVO {
    id: string,
    name: string
}

export interface SetPermissionsDTO {
    roleId: string | null,
    permissionIds: string[]
}

export interface PermissionsVO {
    id: string,
    code: string | null,
    name: string | null,
    type: string | null,
    status: string | null,
    description: string | null
}

export interface PermissionsDTO {
    keyword: string | null,
    pageNum: number,
    pageSize: number,
    status: string | null,
    type: string | null
}

export interface SavePermissionDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null,
    name: string,
    code: string,
    type: string,
    status: string,
    description: string | null
}

export interface GetPermissionVO {
    id: string,
    name: string,
    code: string,
    type: string,
    status: string,
    description: string | null
}