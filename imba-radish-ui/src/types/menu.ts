import { PageRequest } from "./api";

export interface MenuItem {
  id: string;
  path: string;
  component?: string;  // 对应views目录下的组件路径
  name: string;
  icon?: string;
  noAuth?: boolean;  // 是否不需要认证
  parentId?: string;
  type?: string;  // 菜单类型：对应字典 menu_type（1-模块，2-目录，3-菜单）
  visible: number;
  quickEntryFlag?: number;  // 是否在首页快捷入口展示：1-展示，0-不展示
  children?: MenuItem[];
}

export interface GetMenuListVO {
  id: string;
  name: string;
  type: string;
  status: number;
  sortOrder: number;
  icon: string;
  visible: number;
  quickEntryFlag?: number;
  path: string;
  component: string;
  hasChild: boolean;
  parentId: string;
  children?: GetMenuListVO[];
}

export interface GetMenuListDTO {
  pageNum: number;
  pageSize: number;
  keyword: string;
  status: number | null;
  type: string;
  visible: number | null
}

export enum MenuType {
  Module = '1',
  Directory = '2',
  Menu = '3',
  Button = '4'
}

export interface GetMenuVO {
  id: string;
  parentId: string;
  name: string;
  path: string;
  component: string | null;
  icon: string;
  type: string;
  sortOrder: number | null;
  status: number;
  visible: number;
  quickEntryFlag?: number;
  remark: string;
}

export interface SaveMenuDTO {
  /** 编辑时必传，新增时不传 */
  id?: string | null;
  parentId?: string | null;
  name: string;
  path: string;
  component: string;
  icon: string;
  type: string;
  sortOrder: number;
  visible: number;
  quickEntryFlag?: number;
  remark?: string;
}

export interface GetSelectMenuVO {
  id: string;
  name: string;
  parentId?: string | null;
  type?: string;
  sortOrder?: number | null;
  /** 是否不可选为父级（仅用于展开下级路径） */
  disabled?: boolean;
  children?: GetSelectMenuVO[];
}

export interface GetMenuTreeVO {
  id: string;
  name: string;
  parentId: string;
  children: GetMenuTreeVO[];
}

export interface GetAssignedMenuVO {
  id: string;
}

export interface PageMenuTreeVO {
  id: string
  name: string | null
  icon: string | null
  type: string | null
  path: string | null
  component: string | null
  sortOrder: number | null
  status: string | null
  visible: string | null
  quickEntryFlag?: string | null
  hasChild: boolean | null
}

export interface PageMenuTreeDTO extends PageRequest {
  keyword?: string | null;
  status?: string | null;
  type?: string | null;
  parentId?: string | null;
}
