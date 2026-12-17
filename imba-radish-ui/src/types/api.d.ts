/**
 * HTTP 通信基础类型（全项目唯一定义处，勿在其他文件重复声明）
 */

/**
 * 后端通用响应结构（对应 radish-common 的 R<T>）
 */
export interface ApiResponse<T = any> {
  timestamp: number;
  code: number;
  /** 非空时拦截器会将其作为 toast 弹出；业务数据永远走 data，不走 msg */
  msg: string;
  data: T;
  /** 附属信息旁路（批量明细、诊断元数据等非主体数据），主体数据禁止放这里 */
  extra?: Record<string, any>;
}

/**
 * 分页数据结构（对应后端 PageVO<T>）
 */
export interface PaginatedData<T> {
  records: T[];
  total: number;
}

/**
 * 分页请求基类，各模块 Request 用 extends 复用
 */
export interface PageRequest {
  pageNum: number;
  pageSize: number;
}
