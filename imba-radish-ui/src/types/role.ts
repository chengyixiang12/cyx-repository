export interface GetRolesDTO {
    keyword: string;
    status: number | null;
    pageNum: number;
    pageSize: number;
}

export interface SysRoleVO {
    id: string;
    sortOrder: number | null;
    code: string;
    name: string;
    description: string;
    status: number;
    isDefault: number;
    fixRole: number;
}

export interface SaveRoleDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null;
    sortOrder: number;
    code: string;
    name: string;
    description: string;
    status: number;
}

export interface SysRolesVO {
    id: string;
    sortOrder: number;
    code: string;
    name: string;
    description: string;
    status: number;
    isDefault: number;
    fixRole: number;
}

export interface SetMenusDTO {
    roleId: string | null;
    menuIds: string[];
}

export interface GetRoleSelectVO {
    id: string;
    /** 角色编码：流程节点 role:{code} 表达式与按角色过滤用户都依赖它 */
    code: string;
    name: string;
}