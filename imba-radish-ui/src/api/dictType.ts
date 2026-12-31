import { PaginatedData } from '@/types/api';
import { DictTypesVO, DictTypeVO, SaveDictTypeDTO, GetDictTypesDTO } from '@/types/dictType';
import { get, post, put, del } from '@/utils/http'

/**
 * 获取字典类型（复）
 * @param data 
 * @returns 
 */
export async function getDictTypesApi(data: GetDictTypesDTO): Promise<PaginatedData<DictTypesVO>> {
    const res = await post<PaginatedData<DictTypesVO>>('/system/dictType/getDictTypes', data, { flag: true });
    return res.data;
}

/**
 * 获取字典类型（单）
 * @param id 
 */
export async function getDictTypeApi(id: string): Promise<DictTypeVO> {
    const res = await get('/system/dictType', { flag: true, params: { id } });
    return res.data;
}

/**
 * 删除字典类型
 * @param id 
 */
export async function deleteDictTypeApi(id: string) {
    await del('/system/dictType', null, { flag: true, params: { id } })
}

/**
 * 启用字典类型
 * @param id 
 */
export async function enableDictTypeApi(id: string) {
    await get('/system/dictType/enableDictType', { flag: true, params: { id } })
}

/**
 * 禁用字典类型
 * @param id 
 */
export async function forbiddenDictTypeApi(id: string) {
    await get('/system/dictType/forbiddenDictType', { flag: true, params: { id } })
}

/**
 * 添加字典类型
 * @param data 
 */
export async function saveDictTypeApi(data: SaveDictTypeDTO) {
    await post('/system/dictType', data, { flag: true });
}

/**
 * 编辑字典类型
 * @param data 
 */
export async function editDictTypeApi(data: SaveDictTypeDTO) {
    await put('/system/dictType', data, { flag: true })
}