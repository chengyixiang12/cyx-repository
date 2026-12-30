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
    jobClass: string;
    jobClassName: string;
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
    status: string;
    jobParam: string;
    startTime: string | null;
    endTime: string | null;
    jobInterval: number | null;
    intervalType: string;
    scheduleType: string;
    remark: string;
    /** 作业执行类标识（对应后端 @QuartzJob.code） */
    jobClass: string;
}

export interface JobClassVO {
    code: string;
    name: string;
    description: string;
}

export interface GetJobVO {
    id: string;
    jobName: string;
    jobGroup: string;
    cron: string;
    status: number;
    jobParam: string;
    startTime: string | null;
    endTime: string | null;
    jobInterval: number | null;
    intervalType: string;
    scheduleType: string;
    remark: string;
    /** 作业执行类标识（对应后端 @QuartzJob.code） */
    jobClass: string;
}
