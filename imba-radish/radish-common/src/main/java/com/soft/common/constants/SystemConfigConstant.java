package com.soft.common.constants;

import java.util.List;
import java.util.Set;

/**
 * 系统配置业务常量。
 * <p>配置项的显示名、分组、类型、默认值、校验规则与排序等元数据全部由 {@code sys_config} 表维护，
 * 本类仅集中代码消费侧必须引用的配置键、校验规则与基础信息启动补缺数据，
 * 业务代码（Service / Listener / Controller）中不应再散落相关魔法值。
 * Redis 缓存前缀见 {@code com.soft.common.enums.RedisKeyPrefix#SYSTEM_CONFIG}，
 * 分组字典类型见 {@code com.soft.common.constants.DictConstant#CONFIG_BRAND}。</p>
 */
public final class SystemConfigConstant {

    /** 消费侧配置键：仅保留代码中需要读取的键，其余配置项由 sys_config 表动态维护 */
    public static final String APP_NAME = "app.name";
    public static final String APP_LOGO_TEXT = "app.logoText";
    public static final String APP_SLOGAN = "app.slogan";
    public static final String APP_FOOTER_TEXT = "app.footerText";
    public static final String APP_WELCOME_TEXT = "app.welcomeText";

    /**
     * 免登录接口允许返回的配置键白名单：
     * 只有同时满足「表中 public_visible=1、status=1」且键在此白名单内的配置才会被公开接口返回，
     * 属于安全边界，不能仅依赖数据库字段。
     */
    public static final Set<String> PUBLIC_KEYS = Set.of(
            APP_NAME,
            APP_LOGO_TEXT,
            APP_SLOGAN,
            APP_FOOTER_TEXT,
            APP_WELCOME_TEXT
    );

    /** 启停状态（复用通用状态常量） */
    public static final int STATUS_ENABLED = BaseConstant.Status.STATUS_ENABLE;
    public static final int STATUS_DISABLED = BaseConstant.Status.STATUS_BAN;

    /** 值类型与合法取值 */
    public static final String VALUE_TYPE_STRING = "string";
    public static final String VALUE_TYPE_NUMBER = "number";
    public static final String VALUE_TYPE_BOOLEAN = "boolean";
    public static final String BOOLEAN_TRUE = "true";
    public static final String BOOLEAN_FALSE = "false";
    public static final Set<String> VALUE_TYPES = Set.of(
            VALUE_TYPE_STRING, VALUE_TYPE_NUMBER, VALUE_TYPE_BOOLEAN
    );

    /** 基础信息默认分组（与 Flyway V2__sys_config.sql 保持一致） */
    public static final String DEFAULT_GROUP_CODE = "brand";
    public static final String DEFAULT_GROUP_NAME = "基础信息";

    /** 配置键格式：字母开头，仅允许字母、数字、点、下划线或短横线，最长 100 字符 */
    public static final String CONFIG_KEY_PATTERN = "^[a-zA-Z][a-zA-Z0-9._-]{0,99}$";

    /** 元数据字段长度上限 */
    public static final int CONFIG_LABEL_MAX_LENGTH = 100;
    public static final int GROUP_CODE_MAX_LENGTH = 50;
    public static final int GROUP_NAME_MAX_LENGTH = 100;
    public static final int DESCRIPTION_MAX_LENGTH = 500;
    public static final int PLACEHOLDER_MAX_LENGTH = 200;

    /** 配置值中禁止出现的字符（防标签注入） */
    public static final String FORBIDDEN_VALUE_LEFT = "<";
    public static final String FORBIDDEN_VALUE_RIGHT = ">";

    /** 文案中的系统名称占位符 */
    public static final String NAME_PLACEHOLDER = "{name}";

    /** 系统名称默认文案与长度 */
    public static final String DEFAULT_APP_NAME = "萝卜系统";
    public static final int APP_NAME_MAX_LENGTH = 20;
    public static final int APP_LOGO_TEXT_MAX_LENGTH = 2;
    public static final int APP_SLOGAN_MAX_LENGTH = 50;
    public static final int APP_FOOTER_TEXT_MAX_LENGTH = 80;
    public static final int APP_WELCOME_TEXT_MAX_LENGTH = 80;

    /**
     * 基础信息启动补缺的最小数据集（与 Flyway V2__sys_config.sql 保持一致）
     */
    public record DefaultConfig(String key, String value, String label, String defaultValue,
                                int sortOrder, boolean required, int maxLength, boolean publicVisible,
                                String description, String placeholder) {
    }

    public static final List<DefaultConfig> DEFAULT_BRAND_CONFIGS = List.of(
            new DefaultConfig(APP_NAME, DEFAULT_APP_NAME, "系统名称", DEFAULT_APP_NAME, 1, true,
                    APP_NAME_MAX_LENGTH, true,
                    "显示在浏览器标签标题、顶栏以及登录/注册/忘记密码页的品牌区", "请输入系统名称"),
            new DefaultConfig(APP_LOGO_TEXT, "", "Logo 标识字", "", 2, false,
                    APP_LOGO_TEXT_MAX_LENGTH, true,
                    "认证页品牌图标中的文字，留空时自动取系统名称首字", "留空取系统名称首字"),
            new DefaultConfig(APP_SLOGAN, "高效 · 安全 · 易用的后台管理系统", "品牌标语",
                    "高效 · 安全 · 易用的后台管理系统", 3, false,
                    APP_SLOGAN_MAX_LENGTH, true,
                    "显示在认证页品牌名称下方", "请输入品牌标语"),
            new DefaultConfig(APP_FOOTER_TEXT, "© 2024 " + NAME_PLACEHOLDER + " - 后台管理系统", "页脚版权",
                    "© 2024 " + NAME_PLACEHOLDER + " - 后台管理系统", 4, false,
                    APP_FOOTER_TEXT_MAX_LENGTH, true,
                    "主界面页脚文案，" + NAME_PLACEHOLDER + " 会自动替换为系统名称，留空则不显示页脚文案",
                    "例如：© 2024 " + NAME_PLACEHOLDER + " - 后台管理系统"),
            new DefaultConfig(APP_WELCOME_TEXT, "欢迎登录" + NAME_PLACEHOLDER + "，开始今天的工作。", "登录页欢迎语",
                    "欢迎登录" + NAME_PLACEHOLDER + "，开始今天的工作。", 5, false,
                    APP_WELCOME_TEXT_MAX_LENGTH, true,
                    "登录页暂无公告时的提示语，" + NAME_PLACEHOLDER + " 会自动替换为系统名称",
                    "例如：欢迎登录" + NAME_PLACEHOLDER + "，开始今天的工作。")
    );

    private SystemConfigConstant() {
    }
}
