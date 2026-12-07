import { PageRequest } from "./api";

/**
 * 保存用户的请求参数
 */
export interface SaveUserDTO {
    username: string;
    password: string;
    nickname: string;
    deptId: string | null;
    email: string;
    phone: string;
    roleIds: string[];
}

export interface EditUserDTO {
    id: string | null;
    nickname: string | null;
    deptId?: string | null;
    email: string | null;
    phone: string | null;
    roleIds?: string[] | null;
}

export interface GetUserVO {
    id: string;
    username: string | null;
    nickname: string | null;
    email: string | null;
    phone: string | null;
    deptId: string | null;
    roleIds: string[] | null;
    avatar?: string | null;
}

export interface UsersVO {
    id: string;
    username: string;
    phone: string;
    email: string;
    nickname: string;
    enabled: number;
    accountNonLocked: number;
    webIsOnline: number;
    miniProgramIsOnline: number;
}

export interface EditSelfDTO {
    nickname: string | null;
    email: string | null;
    phone: string | null;
    avatar?: string | null;
}

export interface GetUsersDTO extends PageRequest {
    deptId?: string | null;
    nameLikeQry?: string | null;
    enabled?: number | null;
    accountNonLocked?: number | null;
}

/** 用户下拉选项（部门负责人、审批人等场景复用；id 为字符串） */
export interface UserOptionVO {
    id: string;
    username: string;
    nickname: string;
}