package com.soft.common.constants;

/**
 * 正则常量
 */
public final class RegexConstant {

    /**
     * 只包含英文字母和数字的正则
     */
    public final static String USERNAME_PATTERN = "^[a-zA-Z0-9]+$";

    /**
     * 角色编码以ROLE_开头正则
     */
    public final static String ROLE_CODE_HEADER = "^ROLE_.*";

    /**
     * 邮箱正则
     */
    public final static String EMAIL = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$";

    /**
     * 隐藏电话号码正则
     */
    public final static String PHONE_HIDDEN_REGEX = "(\\d{3})\\d{5}(\\d{3})";

    /**
     * 隐藏电话号码示例
     */
    public final static String PHONE_HIDDEN_EXP = "$1*****$2";

    /**
     * 文件hash正则。防止传递路径符
     */
    public final static String FILE_HASH_REGEX = "^[a-fA-F0-9]{32}$";
}
