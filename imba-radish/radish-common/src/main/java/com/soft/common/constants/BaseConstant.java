package com.soft.common.constants;

public final class BaseConstant {

    /**
     * 状态
     */
    public static class Status {
        /**
         * 启用
         */
        public static final Integer STATUS_ENABLE = 1;

        /**
         * 禁用
         */
        public static final Integer STATUS_BAN = 0;
    }

    /**
     * 逻辑删除
     */
    public static class LogicDelete {
        /**
         * 存在
         */
        public static final Integer EXIST = 0;

        /**
         * 删除
         */
        public static final Integer DELETE = 1;
    }

    /**
     * 文件存储位置；统一使用 MinIO
     */
    public static class Minio {
        /**
         * minio 对象存储
         */
        public final static Integer MINIO = 1;
    }

    public static class Permission {
        /**
         * 权限-启用
         */
        public final static Integer ENABLE = 1;
    }

    /**
     * 左下划线
     */
    public final static String LEFT_SLASH = "/";

    /**
     * aes偏移量
     */
    public final static String AES_OFFSET = "0000000001000001";

    /**
     * 登录方式：密码
     */
    public final static String LOGIN_METHOD_PASSWORD = "password";

    /**
     * 登录方式：邮箱
     */
    public final static String LOGIN_METHOD_EMAIL = "email";

    /**
     * 登录方式：邮箱验证码长度
     */
    public final static Integer LOGIN_CAPTCHA_LENGTH = 6;

    public static class Role {
        /**
         * 固定角色标识
         */
        public final static Integer FIX_ROLE_FLAG = 1;

        /**
         * 非固定角色标识
         */
        public final static Integer UN_FIX_ROLE_FLAG = 0;

        /**
         * 默认角色标识
         */
        public final static Integer DEFAULT_ROLE_FLAG = 1;

        /**
         * 非默认角色标识
         */
        public final static Integer UN_DEFAULT_ROLE_FLAG = 0;

        /**
         * 默认管理员角色
         */
        public final static String MANAGER_ROLE_CODE = "ROLE_ADMIN";
    }

    /**
     * tmp文件后缀
     */
    public final static String TMP_SUFFIX = ".tmp";

    /**
     * 缓冲池大小
     */
    public final static Integer BUFFER_SIZE = 1024;

    /**
     * 长整型初始值
     */
    public final static Long LONG_INIT_VAL = 0L;

    /**
     * 整型初始值
     */
    public final static Integer INTEGER_INIT_VAL = 0;

    /**
     * 文件流结束标识
     */
    public final static Long FILE_OVER_SIGN = -1L;

    /**
     * 系统「文件夹」固定主键：根目录上传的文件默认归类到该文件夹（对应 Flyway V6 预置数据）
     */
    public final static Long SYSTEM_FOLDER_ID = 2126672855014608898L;

    /**
     * 最大登录错误次数：5次
     */
    public final static Long MAX_LOGIN_ERROR_TIME = 4L;

    /**
     * 获取密钥时密码校验最大错误次数：5次
     */
    public final static Long MAX_SECRET_KEY_PWD_FAIL = 5L;

    /**
     * 部门层级加1
     */
    public final static Integer DEPT_LEVEL_ADD_ONE = 1;

    /**
     * 十六进制
     */
    public final static Integer SCALE_SIXTEEN = 16;

    /**
     * signum标识——正数
     */
    public final static Integer SIGN_NUM_POSITIVE = 1;

    /**
     * 哈希算法类型
     */
    public final static String TYPE_ALGORITHM = "SHA-256";

    /**
     * 菜单类型——模块（对应字典 menu_type：1）
     */
    public final static String MENU_TYPE_MODULE = "1";

    /**
     * 菜单类型——目录（对应字典 menu_type：2）
     */
    public final static String MENU_TYPE_DIRECTORY = "2";

    /**
     * 菜单类型——菜单（对应字典 menu_type：3）
     */
    public final static String MENU_TYPE_MENU = "3";

    /**
     * 菜单类型——按钮（对应字典 menu_type：4）
     */
    public final static String MENU_TYPE_BUTTON = "4";

    /**
     * 对话标识-用户
     */
    public static final Integer CHAT_TAG_USER = 1;

    /**
     * 对话标识-AI
     */
    public static final Integer CHAT_TAG_AI = 0;

    /**
     * 对话默认标题（新建时使用，首条提问后替换为问题摘要）
     */
    public static final String DIALOGUE_DEFAULT_TITLE = "新对话";

    /**
     * 对话自动生成标题的最大长度
     */
    public static final int DIALOGUE_TITLE_MAX_LENGTH = 30;

    /**
     * 对话最后消息摘要的最大长度（列表预览用）
     */
    public static final int DIALOGUE_PREVIEW_MAX_LENGTH = 200;

    /**
     * 定时任务的默认分组
     */
    public static final String QUARTZ_DEFAULT_GROUP = "default";

    public static class QuartzType {
        /**
         * 定时任务-简单调度
         */
        public static final String QUARTZ_SIMPLE_SCHEDULE = "0";

        /**
         * 定时任务-cron调度
         */
        public static final String QUARTZ_CRON_SCHEDULE = "1";
    }

    /**
     * 定时任务记录
     */
    public static class QuartzRecord {

        /**
         * 执行中
         */
        public static final String STATUS_EXECUTING = "1";

        /**
         * 执行完成
         */
        public static final String STATUS_COMPLETED = "2";

        /**
         * 执行失败
         */
        public static final String STATUS_FAIL = "3";
    }

    /**
     * 密钥
     */
    public static class KeyType {

        /**
         * 加密登录密码的密钥
         */
        public static final Integer LOGIN_PASSWORD_ENCRYPT = 0;

        /**
         * 启动初始化自动生成的登录密码密钥描述
         */
        public static final String LOGIN_KEY_DESCRIPTION = "系统初始化自动生成的登录密码 RSA 密钥";
    }

    /**
     * 监控常量
     */
    public static class Actuator {

        /**
         * 使用率趋势降采样最小点数（动态计算的实际范围：20～200）
         *
         * @deprecated 降采样点数现已根据时间范围动态计算，见
         *
         */
        @Deprecated
        public static final Integer MAX_POINTS = 20;
    }

    /**
     * 密钥类型
     */
    public static class SecretType {

        /**
         * RSA加密
         */
        public static final String SECRET_TYPE_RSA = "1";

        /**
         * AES加密
         */
        public static final String SECRET_TYPE_AES = "2";
    }
}
