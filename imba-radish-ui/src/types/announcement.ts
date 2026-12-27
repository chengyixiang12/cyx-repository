import { PageRequest } from './api'

/** 公告状态：1-已发布，0-草稿 */
export const ANNOUNCEMENT_STATUS = {
  PUBLISHED: 1,
  DRAFT: 0
} as const

export interface AnnouncementVO {
  id: string;
  title: string;
  context: string;
  publishTime: string;
  status: number;
  sortOrder: number | null;
  createTime: string;
  updateTime: string;
}

export interface PageAnnouncementDTO extends PageRequest {
  keyword?: string | null;
  status?: number | null;
  /** 公布开始时间（格式 yyyy-MM-dd HH:mm:ss） */
  publishStartTime?: string | null;
  /** 公布结束时间（格式 yyyy-MM-dd HH:mm:ss） */
  publishEndTime?: string | null;
}

export interface SaveAnnouncementDTO {
  title: string;
  context: string;
  publishTime: string;
  status: number;
  sortOrder: number | null;
}

export interface EditAnnouncementDTO extends SaveAnnouncementDTO {
  id: string;
}

export interface EditAnnouncementStatusDTO {
  id: string;
  status: number;
}
