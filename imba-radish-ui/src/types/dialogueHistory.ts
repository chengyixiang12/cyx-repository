export interface GetDialoguesDTO {
    pageNum: number;
    pageSize: number;
    keyword: string | null;
    /** 最后消息开始时间（yyyy-MM-dd HH:mm:ss） */
    lastMessageStartTime?: string | null;
    /** 最后消息结束时间（yyyy-MM-dd HH:mm:ss） */
    lastMessageEndTime?: string | null;
}

export interface GetDialoguesVO {
    id: string;
    createBy: string;
    createTime: string;
    title: string;
    /** 置顶标识；1：置顶；0：不置顶 */
    topFlag: number | null;
    /** 最后消息时间 */
    lastMessageTime: string | null;
    /** 最后消息摘要 */
    lastMessagePreview: string | null;
    /** 消息条数 */
    messageCount: number | null;
}

export interface SaveDialogueDTO {
    title: string | null
}

export interface SaveDialogueVO {
    /** 新对话主键（雪花 id 以字符串返回，避免精度丢失） */
    id: string;
}

export interface RenameDTO {
    id: string | null;
    title: string;
}

export interface TopDialogueDTO {
    /** 主键 */
    id: string;
    /** 置顶标识；1：置顶；0：不置顶 */
    topFlag: number;
}

export interface GetTitleVO {
    id: string | null;
    title: string | null;
}

/** 分页获取对话明细(倒序分页: 第1页为最新消息) */
export interface GetDialogueDetailsDTO {
    dialogueId: string;
    pageNum: number;
    pageSize: number;
}

export interface DialogueDetailsVO {
    id: string;
    /** 1: 用户; 0: AI */
    tag: number;
    content: string;
    createTime: string;
}
