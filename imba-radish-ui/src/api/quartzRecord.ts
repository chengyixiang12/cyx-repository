import { get, post } from '@/utils/http'
import { GetLogDetailVO, GetParamsVO, GetQuartzRecordListRequest, GetQuartzRecordListVo } from '@/types/quartzRecord'
import { PaginatedData } from '@/types/api';

/**
 * 获取定时任务记录列表
 */
export async function getQuartzRecordListApi(data: GetQuartzRecordListRequest): Promise<PaginatedData<GetQuartzRecordListVo>> {
  const res = await post<PaginatedData<GetQuartzRecordListVo>>('/scheduleRecord/getQuartzRecordList', data, { flag: true });
  return res.data;
}

/**
 * 获取定时任务记录日志详情
 */
export async function getLogDetailApi(id: string): Promise<GetLogDetailVO> {
  const res = await get<GetLogDetailVO>('/scheduleRecord/getLogDetail', { flag: true, params: { id } })
  return res.data;
}

/**
 * 获取定时任务参数详情
 * @param id 
 */
export async function getParamsApi(id: string): Promise<GetParamsVO> {
  const res = await get<GetParamsVO>('/scheduleRecord/getParams', { flag: true, params: { id } })
  return res.data;
}

