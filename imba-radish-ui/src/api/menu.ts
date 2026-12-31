import { PaginatedData } from '@/types/api';
import type { SaveMenuDTO, GetAssignedMenuVO, GetMenuListDTO, GetMenuListVO, GetMenuTreeVO, GetMenuVO, GetSelectMenuVO, MenuItem, PageMenuTreeDTO, PageMenuTreeVO } from '@/types/menu'
import { get, post, del, put } from '@/utils/http'

/**
 * 获取菜单列表
 * @param params 
 * @returns 
 */
export async function getMenuList(params: GetMenuListDTO): Promise<PaginatedData<GetMenuListVO>> {
    const res = await post<PaginatedData<GetMenuListVO>>('/menu/getMenuList', params, { flag: true });
    return res.data;
}

/**
 * 获取菜单详情
 * @param id 
 * @returns 
 */
export async function getMenuApi(id: string): Promise<GetMenuVO> {
    const res = await get<GetMenuVO>('/system/menu/getMenu', { params: { id }, flag: true });
    return res.data;
}

/**
 * 获取菜单树结构
 * @returns 
 */
export async function getSelectMenu(type?: string): Promise<GetSelectMenuVO[]> {
    const res = await get<GetSelectMenuVO[]>('/system/menu/getSelectMenu', { flag: true, params: { type } })
    return res.data;
}

/**
 * 删除菜单
 * @param id 
 */
export async function deleteMenuApi(id: string) {
    await del('/system/menu', null, { params: { id }, flag: true });
}

/**
 * 编辑菜单
 * @param data 
 */
export async function updateMenuStatusApi(data: SaveMenuDTO) {
    await put('/system/menu', data, { flag: true })
}

/**
 * 新增菜单
 * @param data 
 */
export async function addMenuStatusApi(data: SaveMenuDTO) {
    await post('/system/menu', data, { flag: true })
}

/**
 * 启用菜单
 * @param id 
 */
export async function enableMenuApi(id: string) {
    await get('/system/menu/enableMenu', { params: { id }, flag: true })
}

/**
 * 禁用菜单
 * @param id 
 */
export async function disableMenuApi(id: string) {
    await get('/system/menu/disableMenu', { params: { id }, flag: true })
}

/**
 * 获取所有的菜单
 */
export async function getAllMenuTreeApi(): Promise<GetMenuTreeVO[]> {
    const res = await get<GetMenuTreeVO[]>('/system/menu/getMenuTree', { flag: true })
    return res.data;
}

/**
 * 获取已赋予的菜单
 * @param roleId 
 */
export async function getAssignedMenuApi(roleId: string): Promise<GetAssignedMenuVO[]> {
    const res = await get<GetAssignedMenuVO[]>('/system/menu/getAssignedMenu', { flag: true, params: { roleId } });
    return res.data;
}

/**
 * 显示菜单
 * @param id 
 */
export async function menuShowApi(id: string) {
    await get('/system/menu/menuShow', { flag: true, params: { id } })
}

/**
 * 隐藏菜单
 * @param id 
 */
export async function menuHideApi(id: string) {
    await get('/system/menu/menuHide', { flag: true, params: { id } })
}

/**
 * 获取路由
 * @returns 
 */
export async function getMenuRouteApi(): Promise<MenuItem[]> {
    const res = await get<MenuItem[]>('/system/menu/getMenuRoute', { flag: true });
    return res.data;
}

/**
 * 分页查询菜单树
 * @param data 
 * @returns 
 */
export async function pageMenuTreeApi(data: PageMenuTreeDTO): Promise<PaginatedData<PageMenuTreeVO>> {
    const res = await post<PaginatedData<PageMenuTreeVO>>('/system/menu/pageMenuTree', data, { flag: true })
    return res.data;
}