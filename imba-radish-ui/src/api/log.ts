import { PaginatedData } from '@/types/api';
import { GetLogVO, LogDTO, LogsVO } from '@/types/log';
import { get, del, post } from '@/utils/http'

/**
 * 获取日志（复）
 * @param data 
 */
export async function getLogsApi(data: LogDTO): Promise<PaginatedData<LogsVO>> {
    const res = await post('/system/log/getLogs', data, { flag: true });
    return res.data;
}

/**
 * 删除日志
 * @param id 
 */
export async function deleteLogApi(id: string) {
    await del('/system/log', null, { flag: true, params: { id } });
}

/**
 * 获取日志
 * @param id 
 */
export async function getLogDetailApi(id: string): Promise<GetLogVO> {
    const res = await get('/system/log/getLog', { flag: true, params: { id } });
    return res.data;
}