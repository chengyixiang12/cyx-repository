import { post, get, put, del } from '@/utils/http';
import {
  RegionTreeVO,
  RegionVO,
  SaveRegionDTO,
  GetRegionsDTO,
  ImportRegionItem,
  RegionImportResultVO
} from '@/types/region';
import { PaginatedData } from '@/types/api';

/**
 * 获取行政区划树（最多 maxLevel 层，默认 3 层）
 */
export async function getRegionTreeApi(params: { parentId?: string | null; maxLevel?: number } = {}): Promise<RegionTreeVO[]> {
  const res = await get('/system/region/getRegionTree', { flag: true, params });
  return res.data;
}

/**
 * 获取直接下级区划（parentId 为空查顶级区划），懒加载用
 */
export async function getRegionChildrenApi(parentId: string | null): Promise<RegionTreeVO[]> {
  const res = await get('/system/region/getChildren', {
    flag: true,
    params: parentId ? { parentId } : {}
  });
  return res.data;
}

/**
 * 分页查询行政区划
 */
export async function getRegionsApi(data: GetRegionsDTO): Promise<PaginatedData<RegionVO>> {
  const res = await post('/system/region/getRegions', data, { flag: true });
  return res.data;
}

/**
 * 获取行政区划详情
 */
export async function getRegionApi(id: string): Promise<RegionVO> {
  const res = await get('/system/region', { flag: true, params: { id } });
  return res.data;
}

/**
 * 新增行政区划
 */
export async function saveRegionApi(data: SaveRegionDTO) {
  await post('/system/region', data, { flag: true });
}

/**
 * 编辑行政区划
 */
export async function updateRegionApi(data: SaveRegionDTO) {
  await put('/system/region', data, { flag: true });
}

/**
 * 删除行政区划（级联删除下级）
 */
export async function deleteRegionApi(id: string) {
  await del('/system/region', null, { flag: true, params: { id } });
}

/**
 * 批量导入行政区划（按编码 upsert）
 */
export async function importRegionsApi(list: ImportRegionItem[]): Promise<RegionImportResultVO> {
  const res = await post('/system/region/import', list, { flag: true });
  return res.data;
}
