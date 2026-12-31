import { PaginatedData } from '@/types/api';
import { DialogueDetailsVO, GetDialogueDetailsDTO, GetDialoguesDTO, GetDialoguesVO, GetTitleVO, RenameDTO, SaveDialogueDTO, SaveDialogueVO, TopDialogueDTO } from '@/types/dialogueHistory';
import { get, post, del, put } from '@/utils/http'

/**
 * 获取历史对话（复）
 * @param data 
 * @returns 
 */
export async function getDialogueHistoriesApi(data: GetDialoguesDTO): Promise<PaginatedData<GetDialoguesVO>> {
    const res = await post<PaginatedData<GetDialoguesVO>>('/system/dialogue/getDialogues', data, { flag: true });
    return res.data
}

/**
 * 新增对话
 * @param data 
 * @returns 
 */
export async function saveDialogueApi(data: SaveDialogueDTO): Promise<SaveDialogueVO | null> {
    const res = await post<SaveDialogueVO | null>('/system/dialogue/saveDialogue', data, { flag: true })
    return res.data
}

/**
 * 删除对话
 * @param id 
 */
export async function deleteDialogueApi(id: string) {
    del('/system/dialogue/deleteDialogue', null, { flag: true, params: { id } });
}

/**
 * 重命名
 * @param data 
 */
export async function renameApi(data: RenameDTO) {
    put('/system/dialogue/rename', data, { flag: true })
}

/**
 * 置顶/取消置顶
 * @param data 
 */
export async function updateDialogueTopApi(data: TopDialogueDTO) {
    await put('/system/dialogue/top', data, { flag: true })
}

export async function getTitleApi(id: string | null): Promise<GetTitleVO> {
    const res = await get<GetTitleVO>('/system/dialogue/getTitle', { flag: true, params: { id } });
    return res.data;
}

/**
 * 分页获取对话明细（倒序分页，第 1 页为最新消息，用于向上懒加载）
 */
export async function getDialogueDetailsApi(data: GetDialogueDetailsDTO): Promise<PaginatedData<DialogueDetailsVO>> {
    const res = await post<PaginatedData<DialogueDetailsVO>>('/system/dialogueDetails/getDetails', data, { flag: true });
    return res.data;
}