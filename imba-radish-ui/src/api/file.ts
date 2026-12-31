import type { AxiosProgressEvent } from 'axios'
import { post, get, del, put, getBlob } from '@/utils/http';
import { ChunkProgressVO, FilesDTO, FilesVO, FolderContentVO, FolderTreeNodeVO, GetFileByMd5VO, GetFileUrlVO, UploadFileVO } from '@/types/file';
import { PaginatedData } from '@/types/api';

/** 单个分片 / 小文件 / 合并的超时都要比全局 60s 长，慢网络下 5MB 分片很容易超时 */
const CHUNK_TIMEOUT = 5 * 60 * 1000;
const FILE_TIMEOUT = 10 * 60 * 1000;
// 合并是同步写 MinIO，2GB 文件可能要跑几分钟
const MERGE_TIMEOUT = 30 * 60 * 1000;

export interface UploadRequestOptions {
  signal?: AbortSignal;
  /** 已上传字节数（由 axios 的 onUploadProgress 提供） */
  onUploadProgress?: (loaded: number) => void;
  timeout?: number;
}

export interface MergeChunkParams {
    fileMd5: string;
    fileName: string;
    total: number;
    fileSize: number;
    chunkSize: number;
    /** 目标文件夹主键；为空表示根目录 */
    folderId?: string | null;
    signal?: AbortSignal;
}

/**
 * 根据id获取文件
 * @param id 
 * @returns 
 */
export async function getFileByIdApi(id: string): Promise<Blob> {
  const res = await get<Blob>('/system/file/downloadFile', { flag: true, params: { id }, responseType: 'blob'});
  return res.data;
}

/**
 * 上传文件（小文件直传）
 */
export async function uploadFileApi(params: FormData, options: UploadRequestOptions = {}): Promise<UploadFileVO> {
  const res = await post<UploadFileVO>('/system/file/upload', params, {
    flag: true,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: options.timeout ?? FILE_TIMEOUT,
    signal: options.signal,
    onUploadProgress: (event: AxiosProgressEvent) => options.onUploadProgress?.(event.loaded ?? 0)
  })
  return res.data;
}

/**
 * 获取文件（复）
 * @param data 
 * @returns 
 */
export async function getFilesApi(data: FilesDTO): Promise<PaginatedData<FilesVO>> {
  const res = await post<PaginatedData<FilesVO>>('/file/getFiles', data, { flag: true });
  return res.data;
}

/**
 * 获取我的文件（复）
 * @param data 
 * @returns 
 */
export async function getMyFilesApi(data: FilesDTO): Promise<PaginatedData<FilesVO>> {
  const res = await post<PaginatedData<FilesVO>>('/file/getMyFiles', data, { flag: true });
  return res.data;
}

/**
 * 删除文件
 * @param id 
 */
export async function deleteFileApi(id: string): Promise<void> {
  await del('/system/file', null, { params: { id }, flag: true })
}

/**
 * 重命名文件（仅改显示名，物理文件不变）
 * @param id 文件主键
 * @param name 新文件名
 */
export async function renameFileApi(id: string, name: string): Promise<void> {
  await put('/system/file/rename', null, { flag: true, params: { id, name } })
}

/**
 * 下载文件
 * @param id 文件主键
 * @param silent 静默模式：失败时不弹全局错误提示（用于头像等背景加载场景）
 * @returns
 */
export async function downloadFileApi(id: string, silent = false): Promise<Blob> {
  const blob = await getBlob<Blob>('/system/file/downloadFile', { flag: true, params: { id }, silent });
  return blob;
}

/**
 * 上传单个分片
 */
export async function uploadChunkApi(formData: FormData, options: UploadRequestOptions = {}): Promise<void> {
  await post<void>('/system/file/uploadChunk', formData, {
    flag: true,
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: options.timeout ?? CHUNK_TIMEOUT,
    signal: options.signal,
    onUploadProgress: (event: AxiosProgressEvent) => options.onUploadProgress?.(event.loaded ?? 0)
  })
}

/**
 * 合并分片（后端已改为 POST，副作用接口不再用 GET）
 */
export async function mergeChunkApi(params: MergeChunkParams): Promise<UploadFileVO> {
    const { signal, folderId, ...query } = params
    const res = await post<UploadFileVO>('/system/file/mergeChunk', undefined, {
        flag: true,
        params: { ...query, folderId: folderId ?? undefined },
        timeout: MERGE_TIMEOUT,
        signal
    })
    return res.data;
}

/**
 * 获取文件url
 * @param id 
 * @param isInline 是否缩略图展示
 * @returns 
 */
export async function getFileUrlApi(id: string, isInline: string): Promise<GetFileUrlVO> {
  const res = await get<GetFileUrlVO>('/system/file/getFileUrl', { flag: true, params: { id, isInline}});
  return res.data;
}

/**
 * 根据md5获取文件（秒传）；命中时返回文件 id，未命中返回 null
 */
export async function getFileByMd5Api(fileMd5: string, fileName: string, signal?: AbortSignal, folderId?: string | null): Promise<GetFileByMd5VO> {
    const res = await get<GetFileByMd5VO>('/system/file/getFileByMd5', { flag: true, params: { fileMd5, fileName, folderId: folderId ?? undefined }, signal });
    return res.data;
}

/**
 * 校据md5判断文件是否存在
 * @param fileMd5 
 * @param fileName 
 * @returns 
 */
export async function existFileApi(fileMd5: string, fileName: string): Promise<boolean> {
  const res = await get<boolean>('/system/file/existFile', { flag: true, params: { fileMd5, fileName }});
  return res.data;
}

/**
 * 查询可续传的分片；带 fileSize/chunkSize，后端会校验分片长度，损坏的旧分片不会被算作已完成
 */
export async function getUploadProgressApi(
  fileMd5: string,
  fileSize: number,
  chunkSize: number,
  signal?: AbortSignal
): Promise<ChunkProgressVO> {
  const res = await get<ChunkProgressVO>('/system/file/getUploadProgress', {
    flag: true,
    params: { fileMd5, fileSize, chunkSize },
    signal
  });
  return res.data;
}

/**
 * 取消上传时清理服务端已落盘的分片（失败也无所谓，服务端 TTL 会兜底回收）
 */
export async function cancelChunkApi(fileMd5: string): Promise<void> {
    await del('/system/file/cancelChunk', null, { params: { fileMd5 }, flag: true, silent: true })
}

// ==================== 文件夹 ====================

/**
 * 获取文件夹层内容（子文件夹 + 文件分页 + 面包屑）
 */
export async function getFileListApi(data: { folderId?: string | null; keyword?: string; pageNum: number; pageSize: number }): Promise<FolderContentVO> {
    const res = await post('/system/file/list', data, { flag: true });
    return res.data;
}

/**
 * 新建文件夹
 */
export async function addFolderApi(name: string, parentId?: string | null): Promise<void> {
    await post('/system/file/folder', null, { flag: true, params: { name, parentId: parentId ?? undefined } });
}

/**
 * 重命名文件夹
 */
export async function renameFolderApi(id: string, name: string): Promise<void> {
    await put('/system/file/folder', null, { flag: true, params: { id, name } });
}

/**
 * 删除文件夹（非空禁删）
 */
export async function deleteFolderApi(id: string): Promise<void> {
    await del('/system/file/folder', null, { params: { id }, flag: true });
}

/**
 * 获取全部文件夹树
 */
export async function getFolderTreeApi(): Promise<FolderTreeNodeVO[]> {
    const res = await get<FolderTreeNodeVO[]>('/system/file/folderTree', { flag: true });
    return res.data;
}

/**
 * 移动文件到目标文件夹（folderId 为空时后端归入系统文件夹）
 */
export async function moveFileApi(id: string, folderId?: string | null): Promise<void> {
    await put('/system/file/move', null, { flag: true, params: { id, folderId: folderId ?? undefined } });
}
