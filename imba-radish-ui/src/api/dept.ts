import { post, get, put, del, postBlob } from '@/utils/http';
import { DeptTreeVO, DeptVO, SaveDeptDTO, ExportDeptFile, GetDeptsDTO, GetDeptsVO } from '@/types/dept';
import { PaginatedData } from '@/types/api';

/**
 * 
 * @returns 获取部门树
 */
export async function getDeptTreeApi(id: string | null): Promise<DeptTreeVO[]> {
  const res = await get('/system/dept/getDeptTree', { flag: true, params: { id }});
  return res.data;
}

/**
 * 获取部门（复）
 * @param data 
 * @returns 
 */
export async function getDeptsApi(data: GetDeptsDTO): Promise<PaginatedData<GetDeptsVO>> {
  const res = await post('/system/dept/getDepts', data, { flag: true });
  return res.data;
}

/**
 * 删除部门
 * @param id 
 */
export async function deleteDeptApi(id: string) {
  await del('/system/dept', null, { flag: true, params: { id } })
}

/**
 * 添加部门
 * @param data 
 */
export async function saveDeptApi(data: SaveDeptDTO) {
  await post('/system/dept', data, { flag: true })
}

/**
 * 编辑部门
 * @param data 
 */
export async function updateDeptApi(data: SaveDeptDTO) {
  await put('/system/dept', data, { flag: true })
}

/**
 * 获取部门（单）
 * @param id 
 */
export async function getDeptApi(id: string): Promise<DeptVO> {
  const res = await get('/system/dept', { params: { id }, flag: true })
  return res.data;
}

/**
 * 导出部门
 * @param ids 
 */
export async function exportDept(ids: string[], fileName: string): Promise<ExportDeptFile> {
  const { blob, filename } = await postBlob<Blob>('/system/dept/exportDept', { ids, fileName }, { flag: true })
  return { blob, filename };
}