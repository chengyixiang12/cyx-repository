import { PaginatedData } from '@/types/api';
import { GetAssignPerVO, GetAllPermissionVO, PermissionsDTO, PermissionsVO, SavePermissionDTO, GetPermissionVO } from '@/types/permission';
import { get, post, put, del } from '@/utils/http';

/**
 * 获取所有权限
 * @param id 
 * @returns 
 */
export async function getAllPermissionsApi(): Promise<GetAllPermissionVO[]> {
    const res = await get<GetAllPermissionVO[]>('/system/permission/getAllPermission', { flag: true });
    return res.data;
}

/**
 * 获取被赋予的权限
 * @param id 
 * @returns 
 */
export async function getAssignPerApi(id: string): Promise<GetAssignPerVO[]> {
    const res = await get<GetAssignPerVO[]>('/system/permission/getAssignPer', { flag: true, params: { roleId: id } });
    return res.data;
}

/**
 * 获取权限列表
 * @param data 
 * @returns 
 */
export async function getPermissionsApi(data: PermissionsDTO): Promise<PaginatedData<PermissionsVO>> {
    const res = await post<PaginatedData<PermissionsVO>>('/system/permission/getPermissions', data, { flag: true });
    return res.data;
}

/**
 * 新增权限
 * @param data 
 */
export async function savePermissionApi(data: SavePermissionDTO) {
    await post('/system/permission', data, { flag: true });
}

/**
 * 编辑权限
 * @param data 
 */
export async function editPermissionApi(data: SavePermissionDTO) {
    await put('/system/permission', data, { flag: true });
}

/**
 * 删除权限
 * @param id 
 */
export async function deletePermissionApi(id: string) {
    await del('/system/permission', null, { params: { id }, flag: true });
}

/**
 * 启用权限
 * @param id 
 */
export async function enablePermissionApi(id: string) {
    await get('/system/permission/enablePermission', { params: { id }, flag: true });
}

/**
 * 禁用权限
 * @param id 
 */
export async function forbiddenPermissionApi(id: string) {
    await get('/system/permission/forbiddenPermission', { params: { id }, flag: true });
}

/**
 * 获取权限详情
 * @param id 
 * @returns 
 */
export async function getPermissionApi(id: string): Promise<GetPermissionVO> {
    const res = await get<GetPermissionVO>('/system/permission/getPermission', { flag: true, params: { id } });
    return res.data;
}