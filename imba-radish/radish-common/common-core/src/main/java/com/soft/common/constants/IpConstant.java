package com.soft.common.constants;

/**
 * 客户端 IP 解析相关常量
 */
public final class IpConstant {

    private IpConstant() {
    }

    /**
     * 反向代理写入客户端真实 IP 的请求头
     */
    public static final String HEADER_X_FORWARDED_FOR = "X-Forwarded-For";

    /**
     * IPv6 零压缩标记
     */
    public static final String IPV6_COMPRESS = "::";

    /**
     * IPv6 zone id 分隔符
     */
    public static final String IPV6_ZONE_SEPARATOR = "%";
}
