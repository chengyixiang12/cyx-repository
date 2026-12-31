import { PaginatedData } from '@/types/api';
import { SetPermissionsDTO } from '@/types/permission';
import { GetRolesDTO, SaveRoleDTO, GetRoleSelectVO, SetMenusDTO, SysRoleVO, SysRolesVO } from '@/types/role';
import { get, post, put, del } from '@/utils/http';

/**
 * 获取角色列表
 * @param data 
 * @returns 
 */
export async function getRolesApi(data: GetRolesDTO): Promise<PaginatedData<SysRolesVO>> {
    const res = await post<PaginatedData<SysRolesVO>>('/system/role/getRoles', data, { flag: true });
    return res.data;
}

/**
 * 根据id获取角色
 * @param id 
 * @returns 
 */
export async function getRoleApi(id: string): Promise<SysRoleVO> {
    const res = await get<SysRoleVO>('/system/role/getRole', { params: { id }, flag: true })
    return res.data;
}

/**
 * 添加角色
 * @param params 
 */
export async function addRoleApi(data: SaveRoleDTO) {
    await post('/system/role', data, { flag: true })
}

/**
 * 编辑角色
 * @param data 
 */
export async function updateRoleApi(data: SaveRoleDTO) {
    await put('/system/role', data, { flag: true })
}

/**
 * 
 * @param id 删除角色
 */
export async function deleteRoleApi(id: string) {
    await del('/system/role', null, { flag: true, params: { id } })
}

/**
 * 启用角色
 * @param id 
 */
export async function enableRoleApi(id :string) {
    await get('/system/role/enableRole', { flag: true, params: { id } })
}

/**
 * 禁用角色
 * @param id 
 */
export async function forbiddenRoleApi(id :string) {
    await get('/system/role/forbiddenRole', { params: { id }, flag: true })
}

/**
 * 设置默认角色
 * @param id 
 */
export async function setDefaultRoleApi(id :string) {
    await get('/system/role/setDefaultRole', { params: { id }, flag: true })
}

/**
 * 设置固定角色
 * @param id 
 */
export async function setFixRoleApi(id :string) {
    await get('/system/role/setFixRole', { flag: true, params: { id } })
}

/**
 * 取消固定角色
 * @param id 
 */
export async function cancelFixRoleApi(id :string) {
    await get('/system/role/cancelFixRole', { flag: true, params: { id } })
}

/**
 * 赋予权限
 * @param data 
 */
export async function updateRolePermissionsApi(data: SetPermissionsDTO) {
    await post('/system/role/setPermissions', data, { flag: true })
}

/**
 * 赋予菜单
 * @param data 
 */
export async function updateRoleMenusApi(data: SetMenusDTO) {
    await post('/system/role/setMenus', data, { flag: true })
}

/**
 * 获取角色的下拉框数据
 */
export async function getRoleSelectApi(): Promise<GetRoleSelectVO[]> {
    const res = await get<GetRoleSelectVO[]>('/system/role/getRoleSelect', { flag: true })
    return res.data
}