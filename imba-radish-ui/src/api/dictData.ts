import { PaginatedData } from '@/types/api';
import { DictDatasDTO, DictDatasVO, DictDataVO, SaveDictDataDTO } from '@/types/dictData';
import { get, post, put, del } from '@/utils/http'

/**
 * 根据字典类型获取字典映射（value -> label）
 * @param dictType 字典类型
 */
export async function getDictMapApi(dictType: string): Promise<Record<string, string>> {
    const res = await get<Record<string, string>>('/system/dictData/getDictMap', { flag: true, params: { dictType } });
    return res.data;
}

/**
 * 获取字典数据（复）
 * @param data 
 */
export async function getDictDatasApi(data: DictDatasDTO): Promise<PaginatedData<DictDatasVO>> {
    const res = await post<PaginatedData<DictDatasVO>>('/system/dictData/getDictDatas', data, { flag: true });
    return res.data;
}

/**
 * 删除字典数据
 * @param id 
 */
export async function deleteDictDataApi(id: string) {
    await del('/system/dictData', null, { flag: true, params: { id } })
}

/**
 * 启用字典数据
 * @param id 
 */
export async function enableDictDataApi(id: string) {
    await get('/system/dictData/enableDictData', { flag: true, params: { id } });
}

/**
 * 禁用字典数据
 * @param id 
 */
export async function forbiddenDictDataApi(id: string) {
    await get('/system/dictData/forbiddenDictData', { flag: true, params: { id } });
}

/**
 * 添加字典数据
 * @param data 
 */
export async function saveDictDataApi(data: SaveDictDataDTO) {
    await post('/system/dictData', data, { flag: true });
}

/**
 * 编辑字典数据
 * @param data 
 */
export async function editDictDataApi(data: SaveDictDataDTO) {
    await put('/system/dictData', data, { flag: true });
}

/**
 * 获取字典数据（单）
 * @param id 
 */
export async function getDictDataApi(id: string): Promise<DictDataVO> {
    const res = await get('/system/dictData', { flag: true, params: { id } });
    return res.data;
}

/**
 * 设置默认
 * @param id 
 * @param dictType 
 */
export async function setDefaultRoleApi(id: string, dictTypeId: string) {
    await get('/system/dictData/setDefaultData', { flag: true, params: { id, dictTypeId } })
}