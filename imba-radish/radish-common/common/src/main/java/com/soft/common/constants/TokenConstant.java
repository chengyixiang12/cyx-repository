package com.soft.common.constants;

public final class TokenConstant {
    /**
     * token前缀
     */
    public final static String TOKEN_PREFIX = "Bearer ";

    /**
     * token前缀截取长度
     */
    public final static Integer TOKEN_PREFIX_LENGTH = 7;

    /**
     * token 身份 Hash 中用户名字段名
     */
    public static final String TOKEN_HASH_FIELD_USERNAME = "username";

    /**
     * token 身份 Hash 中用户 ID 字段名（值为字符串，避免 Long 精度丢失）
     */
    public static final String TOKEN_HASH_FIELD_USER_ID = "userId";
}
