import { PaginatedData } from '@/types/api';
import { SaveJobDTO, GetJobVO, GetQuartzTasksDTO, GetQuartzTasksVO, JobClassVO } from '@/types/quartz';
import { get, put, post, del } from '@/utils/http'

/**
 * 获取定时任务执行类下拉选项
 */
export async function getJobClassesApi(): Promise<JobClassVO[]> {
  const res = await get<JobClassVO[]>('/system/scheduleJob/jobClasses', { flag: true });
  return res.data;
}

/**
 * 获取定时任务列表
 * @param data 
 * @returns 
 */
export async function getQuartzTasksApi(data: GetQuartzTasksDTO): Promise<PaginatedData<GetQuartzTasksVO>> {
    const res = await post<PaginatedData<GetQuartzTasksVO>>('/system/scheduleJob/getQuartzTasks', data, { flag: true });
    return res.data;
}

/**
 * 启动任务
 * @param id 任务id
 */
export async function startJobApi(id: string): Promise<void> {
  await get('/system/scheduleJob/startJob', { flag: true, params: { id } });
}

/**
 * 暂停任务
 * @param id 任务id
 */
export async function stopJobApi(id: string): Promise<void> {
  await get('/system/scheduleJob/stopJob', { flag: true, params: { id } });
}

/**
 * 解析cron表达式
 * @param cron 
 * @returns 
 */
export async function parseCronApi(cron: string): Promise<string[]> {
  const res = await get<string[]>('/system/scheduleJob/parseCron', { flag: true, params: { cronExpress: cron } });
  return res.data;
}

/**
 * 新增任务
 * @param data 
 */
export async function createJobApi(data: SaveJobDTO): Promise<void> {
  await post('/system/scheduleJob/createJob', data, { flag: true });
}

/**
 * 获取任务详情
 * @param id 任务id
 * @returns 
 */
export async function getJobApi(id: number): Promise<GetJobVO> {
  const res = await get<GetJobVO>('/system/scheduleJob/getJob', { flag: true, params: { id } });
  return res.data;
}

/**
 * 修改任务
 * @param data 
 */
export async function editJobApi(data: SaveJobDTO): Promise<void> {
  await put('/system/scheduleJob/editJob', data, { flag: true });
}

/**
 * 删除任务
 * @param param 任务id
 */
export async function deleteJobApi(id: string): Promise<void> {
  await del('/system/scheduleJob/deleteJob', null, { flag: true, params: { id } });
}

/**
 * 立即执行
 * @param id 
 */
export async function execImmediately(id: string): Promise<void> {
  await get('/system/scheduleJob/execImmediately', { flag: true, params: { id } });
}