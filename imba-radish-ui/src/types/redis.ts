/**
 * Redis 缓存监控相关类型
 */

export interface RedisOverviewVO {
    dbSize?: number;
    redisVersion?: string;
    usedMemoryHuman?: string;
    usedMemoryBytes?: number;
    maxMemoryHuman?: string;
    memFragmentationRatio?: number;
    connectedClients?: number;
    keyspaceHits?: number;
    keyspaceMisses?: number;
    hitRate?: number;
    uptimeDays?: number;
}

export interface RedisPrefixGroupVO {
    prefix: string;
    businessName: string;
    keyCount: number;
    sensitive: boolean;
}

export interface RedisKeyVO {
    key: string;
    type: string;
    ttlSeconds: number;
    sensitive: boolean;
}

export interface RedisKeyListVO {
    records: RedisKeyVO[];
    total: number;
    truncated: boolean;
    scanned: number;
}

export interface RedisKeyValueVO {
    key: string;
    type: string;
    ttlSeconds: number;
    masked: boolean;
    maskReason?: string;
    value?: any;
    entryCount: number;
    truncated: boolean;
    parseFailed: boolean;
}
