/** 系统配置项（含元数据与当前值） */
export interface SystemConfigItemVO {
    /** 配置记录 ID（字符串，避免长整型精度丢失） */
    id: string;
    /** 状态：1 启用，0 停用 */
    status: number;
    /** 配置键 */
    key: string;
    /** 配置项显示名 */
    label: string;
    /** 分组编码 */
    group: string;
    /** 分组显示名 */
    groupName: string;
    /** 值类型：string / number / boolean */
    type: string;
    /** 当前配置值 */
    value: string;
    /** 默认值 */
    defaultValue: string;
    /** 是否必填 */
    required: boolean;
    /** 最大字符数 */
    maxLength: number;
    /** 配置项说明 */
    description: string;
    /** 输入框占位提示 */
    placeholder: string;
    /** 是否允许未登录页面读取 */
    publicVisible: boolean;
    /** 排序号 */
    sort: number;
}

/** 批量保存系统配置请求 */
export interface SaveSystemConfigsDTO {
    /** 配置键值对：key -> value */
    values: Record<string, string>;
}

/** 新增或编辑系统配置项请求 */
export interface SaveSystemConfigItemDTO {
    /** 记录 ID，编辑时必传，新增时不传 */
    id?: string;
    /** 配置键 */
    configKey: string;
    /** 配置项显示名 */
    configLabel: string;
    /** 分组编码 */
    configGroup: string;
    /** 分组显示名 */
    configGroupName: string;
    /** 值类型：string / number / boolean */
    valueType: string;
    /** 默认值 */
    defaultValue?: string;
    /** 新增时的初始值 */
    configValue?: string;
    /** 排序号 */
    sortOrder?: number;
    /** 是否必填 */
    required?: boolean;
    /** 最大字符数，0 表示不限制 */
    maxLength?: number;
    /** 是否允许匿名读取 */
    publicVisible?: boolean;
    /** 配置项说明 */
    description?: string;
    /** 输入框占位提示 */
    placeholder?: string;
    /** 状态：1 启用，0 停用 */
    status?: number;
}
