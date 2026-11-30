export interface LogsVO {
    id: string;
    nickname: string;
    moduleName: string;
    requestMethod: string;
    statusCode: number;
    executionTime: number;
    operationDesc: string;
    logLevel: string;
    createTime: string;
}

export interface LogDTO {
    requestMethod: string;
    keyword: string;
    statusCode: number | null;
    startTime: string;
    endTime: string;
    pageNum: number;
    pageSize: number;
    logLevel: string;
}

/**
 * 日志详情（对应后端 GetLogVO）
 */
export interface GetLogVO {
    id: string;
    createTime: string;
    nickname: string;
    /** 日志级别 */
    logLevel: string;
    ipAddress: string;
    requestUrl: string;
    requestMethod: string;
    requestParams: string | null;
    responseParams: string | null;
    operationDesc: string | null;
    executionTime: string;
    moduleName: string | null;
    statusCode: string;
    exceptionInfo: string | null;
    osBrowserInfo: string | null;
    /** 1-登录日志，2-注册日志，3-业务操作日志 */
    type: string;
}