// src/types/api.ts

import { AxiosRequestConfig } from "axios";

// ApiResponse 统一从 './api' 导出，此处不再重复定义
import type { ApiResponse } from "./api";
export type { ApiResponse };

/**
 * 请求错误类型（http.ts 拦截器 reject 的载体，含原始 axios 错误信息）
 */
export interface ApiError extends Error {
  response?: {
    data?: ApiResponse;
    status?: number;
  };
  config?: {
    url?: string;
  };
}

/**
 * http.ts 扩展的请求配置：flag 触发拦截器提示、silent 静默失败
 */
export interface RequestConfig extends AxiosRequestConfig {
  params?: Record<string, any>;
  flag?: boolean;
  silent?: boolean;
  responseType?: "blob" | "arraybuffer" | "json" | "text" | "stream";
}