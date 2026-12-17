export interface GetQuartzTasksDTO  {
    pageNum: number;
    pageSize: number;
    keyword: string;
    status: string | null;
}

export interface GetQuartzTasksVO {
    id: string;
    jobName: string;
    jobGroup: string;
    cron: string;
    jobType: string;
    status: number;
    successNum: number;
    failNum: number;
    executingNum: number;
}

/**
 * 新增/编辑定时任务共用（后端 CreateJobDTO / EditJobDTO 结构一致，仅差 id）
 */
export interface SaveJobDTO {
    /** 编辑时必传，新增时不传 */
    id?: string | null;
    jobName: string;
    jobGroup: string;
    cron: string;
    jobType: string;
    status: string;
    jobParam: string;
    startTime: string | null;
    endTime: string | null;
    jobInterval: number | null;
    intervalType: string;
    scheduleType: string;
    remark: string;
    jobClass: string;
}

export interface GetJobVO {
    id: string;
    jobName: string;
    jobGroup: string;
    cron: string;
    jobType: string;
    status: number;
    jobParam: string;
    startTime: string | null;
    endTime: string | null;
    jobInterval: number | null;
    intervalType: string;
    scheduleType: string;
    remark: string;
    jobClass: string;
}
