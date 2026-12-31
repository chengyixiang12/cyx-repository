import { get, post, put } from '@/utils/http';
import type { SaveSystemConfigItemDTO, SaveSystemConfigsDTO, SystemConfigItemVO } from '@/types/systemConfig';

/**
 * 获取公开的系统配置（免登录，供认证页与全站品牌展示）
 * 静默请求：失败时由调用方回退默认值/缓存，不弹全局提示
 */
export async function getPublicSystemConfigApi(timeout = 1500): Promise<Record<string, string>> {
    const res = await get<Record<string, string>>('/system/systemConfig/public', { silent: true, timeout });
    return res.data;
}

/**
 * 获取系统配置列表（含配置项元数据与当前值）
 */
export async function getSystemConfigListApi(): Promise<SystemConfigItemVO[]> {
    const res = await get<SystemConfigItemVO[]>('/system/systemConfig/list');
    return res.data;
}

/**
 * 批量保存系统配置
 */
export async function saveSystemConfigsApi(data: SaveSystemConfigsDTO): Promise<void> {
    await put('/system/systemConfig', data);
}

/** 新增系统配置项（含元数据） */
export async function createSystemConfigItemApi(data: SaveSystemConfigItemDTO): Promise<void> {
    await post('/system/systemConfig/item', data);
}

/** 编辑系统配置项（含元数据与启停状态） */
export async function updateSystemConfigItemApi(data: SaveSystemConfigItemDTO): Promise<void> {
    await put('/system/systemConfig/item', data);
}
