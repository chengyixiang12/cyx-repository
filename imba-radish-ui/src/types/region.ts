/** 行政区划树节点（懒加载：hasChildren 标识是否还有下级） */
export interface RegionTreeVO {
  id: string;
  parentId?: string | null;
  code: string;
  name: string;
  shortName?: string | null;
  /** 1 省级 2 地级 3 县级 4 乡镇街道 5 村社区 */
  level: number;
  sortOrder?: number;
  /** 1 启用 0 停用 */
  status?: number;
  updateTime?: string | null;
  hasChildren?: boolean;
  children?: RegionTreeVO[];
}

/** 新增 / 编辑弹窗的表单模型 */
export interface RegionFormModel {
  id: string | null;
  name: string;
  code: string;
  shortName: string | null;
  parentId: string | null;
  longitude: number | null;
  latitude: number | null;
  sortOrder: number;
  status: number;
  remark: string | null;
}

/** 行政区划详情 / 列表项 */
export interface RegionVO {
  id: string;
  parentId?: string | null;
  parentCode?: string | null;
  parentName?: string | null;
  code: string;
  name: string;
  shortName?: string | null;
  level: number;
  longitude?: number | null;
  latitude?: number | null;
  sortOrder?: number | null;
  status: number;
  remark?: string | null;
  updateTime?: string | null;
}

export interface GetRegionsDTO {
  keyword: string;
  level: number | null;
  status: number | null;
  pageNum: number;
  pageSize: number;
}

/** 新增 / 编辑提交体（编辑时带 id） */
export interface SaveRegionDTO {
  id?: string | null;
  code: string;
  name: string;
  shortName?: string | null;
  parentId?: string | null;
  longitude?: number | null;
  latitude?: number | null;
  sortOrder?: number | null;
  status?: number | null;
  remark?: string | null;
}

/** 导入项（一行一个区划） */
export interface ImportRegionItem {
  code: string;
  name: string;
  shortName?: string | null;
  parentCode?: string | null;
  longitude?: number | null;
  latitude?: number | null;
  sortOrder?: number | null;
  status?: number | null;
  remark?: string | null;
}

export interface RegionImportResultVO {
  total: number;
  inserted: number;
  updated: number;
  failed: number;
  errors?: string[];
}
