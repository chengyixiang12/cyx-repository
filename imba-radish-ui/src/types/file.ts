export interface UploadFileVO {
    fileId: string;
    fileName: string;
}

export interface FilesVO {
    id: string;
    location: string;
    locationName?: string;
    fileSize: number;
    originalName: string;
    fileSuffix?: string;
    folderId?: string;
    createTime: string;
    createBy: string;
}

export interface FilesDTO {
    pageNum: number;
    pageSize: number;
    keyword: string;
}

export interface ChunkProgressVO {
    /** 校验过长度、可安全续传的分片索引 */
    uploadedIndices: number[];
    uploadedCount?: number;
}

export interface FolderVO {
    id: string;
    name: string;
    parentId?: string | null;
    createTime?: string;
    /** 直属文件数量 */
    fileCount?: number;
}

export interface FolderTreeNodeVO {
    id: string;
    name: string;
    children?: FolderTreeNodeVO[];
}

export interface FileListDTO {
    /** 文件夹主键；不传表示根目录；有关键字时后端忽略此值做全局搜索 */
    folderId?: string | null;
    keyword?: string;
    pageNum: number;
    pageSize: number;
}

export interface FolderContentVO {
    folders: FolderVO[];
    files: { records: FilesVO[]; total: number };
    /** 面包屑路径，根目录 → 当前层 */
    breadcrumb: FolderVO[];
    currentFolder?: FolderVO | null;
}

export interface GetFileUrlVO {
    url: string;
}

export interface GetFileByMd5VO {
    id: string;
}