import { PaginatedData } from '@/types/api'
import {
  AnnouncementVO,
  EditAnnouncementDTO,
  EditAnnouncementStatusDTO,
  PageAnnouncementDTO,
  SaveAnnouncementDTO
} from '@/types/announcement'
import { get, post, put, del } from '@/utils/http'

/** 分页查询公告 */
export async function getAnnouncementsApi(data: PageAnnouncementDTO): Promise<PaginatedData<AnnouncementVO>> {
  const res = await post<PaginatedData<AnnouncementVO>>('/system/announcement/page', data, { flag: true })
  return res.data
}

/** 获取公告详情 */
export async function getAnnouncementApi(id: string): Promise<AnnouncementVO> {
  const res = await get<AnnouncementVO>('/system/announcement', { flag: true, params: { id } })
  return res.data
}

/** 新增公告 */
export async function saveAnnouncementApi(data: SaveAnnouncementDTO) {
  await post('/system/announcement', data, { flag: true })
}

/** 编辑公告 */
export async function editAnnouncementApi(data: EditAnnouncementDTO) {
  await put('/system/announcement', data, { flag: true })
}

/** 发布/撤回公告 */
export async function updateAnnouncementStatusApi(data: EditAnnouncementStatusDTO) {
  await put('/system/announcement/status', data, { flag: true })
}

/** 删除公告 */
export async function deleteAnnouncementApi(id: string) {
  await del('/system/announcement', null, { flag: true, params: { id } })
}
