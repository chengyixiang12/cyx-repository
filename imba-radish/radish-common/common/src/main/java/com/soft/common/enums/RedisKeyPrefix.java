package com.soft.common.enums;

import lombok.Getter;

/**
 * Redis key 前缀枚举
 * <p>统一管理所有业务前缀：中文含义用于缓存监控展示，敏感标记用于值脱敏。
 * 新增缓存前缀时在此追加枚举项，监控模块自动识别，无需另行登记。</p>
 *
 * @auther cyx
 *  redis key 前缀枚举（原 RedisConstant 常量类升级）
 * @date 2024/10/25 17:32
 **/
@Getter
public enum RedisKeyPrefix {

    /**
     * 用户鉴权
     */
    AUTHORIZATION_USERNAME("radish:token:", "用户登录凭证（token）", true),

    /**
     * token 对应的用户 ID（字符串，避免精度丢失）。
     * <p>网关鉴权专用，与 {@link #AUTHORIZATION_USERNAME} 同生命周期；刻意不复用
     * {@link #USER_INFO}：后者是 Spring Cache 的用户明细缓存，会被用户编辑等操作的
     * {@code @CacheEvict} 清除，若网关依赖它会导致编辑自己后立刻 401。</p>
     */
    TOKEN_USER_ID("radish:token:user:", "token 对应的用户ID", true),

    /**
     * 邮箱验证码
     */
    EMAIL_CAPTCHA_KEY("radish:email:captcha:", "邮箱验证码", true),

    /**
     * 忘记密码验证码（与登录/注册验证码分开，避免同一验证码被跨流程使用）
     */
    FORGET_PASSWORD_CAPTCHA_KEY("radish:email:forget-password:", "忘记密码验证码", true),

    /**
     * 用户信息，tips：此处的"::"不能改为":"
     */
    USER_INFO("radish:users::", "用户信息缓存", true),

    /**
     * 登录滑块验证码：值为拼图缺口横向坐标
     */
    LOGIN_SLIDER_CAPTCHA("radish:slider:captcha:", "登录滑块验证码", true),

    /**
     * 登录滑块验证通过标记：校验通过后写入，登录时一次性消费
     */
    LOGIN_SLIDER_VERIFIED("radish:slider:verified:", "登录滑块验证通过标记", true),

    /**
     * 用户登录错误次数
     */
    USER_LOGIN_ERROR_TIME("radish:login-error-time:", "用户登录错误次数", true),

    /**
     * 获取密钥时密码校验失败次数
     */
    SECRET_KEY_PWD_FAIL("radish:secret-key-pwd-fail:", "密钥获取密码校验失败次数", true),

    /**
     * 公钥；tips：此处的"::"不能改为":"，与 Spring Cache 默认 key 分隔符一致
     */
    RSA_PUBLIC_KEY("radish:rsa:public::", "RSA 公钥", true),

    /**
     * 私钥；tips：此处的"::"不能改为":"，与 Spring Cache 默认 key 分隔符一致
     */
    RSA_PRIVATE_KEY("radish:rsa:private::", "RSA 私钥", true),

    /**
     * 限流
     */
    RATE_LIMIT_KEY("radish:rate:limit:", "接口限流", false),

    /**
     * 分片文件key
     */
    SLICE_FILE_KEY("radish:slice:keys:", "分片文件 key", false),

    /**
     * 分片文件索引key
     */
    SLICE_FILE_INDEX_KEY("radish:slice:index:", "分片文件索引", false),

    /**
     * 分片文件hash
     */
    SLICE_FILE_INFO("radish:slice:hash:", "分片文件 hash", false),

    /**
     * 锁key
     */
    LOCK_KEY("radish:lock:", "分布式锁", false),

    /**
     * 字典key-value缓存key，tips：此处的"::"不能改为":"
     */
    DICT_KEY("radish:dict::", "字典缓存", false),

    /**
     * 用户在线设备，Hash 结构：key = 前缀 + userId，field = deviceType，value = token
     */
    USER_DEVICES("radish:user-devices:", "用户在线设备", true),

    /**
     * 客户端指纹，按用户 + 设备类型存储：前缀 + userId + ":" + deviceType
     */
    FINGERPRINT("radish:fingerprint:", "客户端指纹", true),

    /**
     * 文件url签名
     */
    FILE_SIGNATURE_URL("radish:file-signature-url:", "文件 URL 签名", false),

    /**
     * 接口访问控制
     */
    ACCESS_CONTROL("radish:access-control:", "接口访问控制", false),

    /**
     * ping的状态，如果客户端回复，则删除该缓存；如果客户端没有回复，则在下一次心跳时，将其关闭
     */
    PING_STATUS("radish:ping-status:", "客户端心跳状态", false),

    /**
     * 系统配置缓存，tips：此处的"::"不能改为":"
     */
    SYSTEM_CONFIG("radish:sys:config::", "系统配置缓存", false);

    /**
     * 系统配置 Spring Cache 缓存名（不含 {@code ::}，供 {@code @CacheConfig} 与 {@code CacheManager#getCache} 引用）。
     * 实际 Redis key 为 {@link #SYSTEM_CONFIG} 的 prefix + 缓存 key。
     */
    public static final String SYSTEM_CONFIG_CACHE_NAME = "radish:sys:config";

    /**
     * RSA 公钥 Spring Cache 缓存名（不含 {@code ::}），实际 Redis key 为 {@link #RSA_PUBLIC_KEY} 的 prefix + 用途类型。
     */
    public static final String RSA_PUBLIC_KEY_CACHE_NAME = "radish:rsa:public";

    /**
     * RSA 私钥 Spring Cache 缓存名（不含 {@code ::}），实际 Redis key 为 {@link #RSA_PRIVATE_KEY} 的 prefix + 用途类型。
     */
    public static final String RSA_PRIVATE_KEY_CACHE_NAME = "radish:rsa:private";

    /**
     * 用户信息 Spring Cache 缓存名（不含 {@code ::}），实际 Redis key 为 {@link #USER_INFO} 的 prefix + 用户名。
     */
    public static final String USER_INFO_CACHE_NAME = "radish:users";

    static {
        if (!SYSTEM_CONFIG.getPrefix().equals(SYSTEM_CONFIG_CACHE_NAME + "::")) {
            throw new IllegalStateException("系统配置缓存名与 RedisKeyPrefix.SYSTEM_CONFIG 前缀不一致");
        }
        if (!USER_INFO.getPrefix().equals(USER_INFO_CACHE_NAME + "::")) {
            throw new IllegalStateException("用户信息缓存名与 RedisKeyPrefix.USER_INFO 前缀不一致");
        }
        if (!RSA_PUBLIC_KEY.getPrefix().equals(RSA_PUBLIC_KEY_CACHE_NAME + "::")) {
            throw new IllegalStateException("RSA 公钥缓存名与 RedisKeyPrefix.RSA_PUBLIC_KEY 前缀不一致");
        }
        if (!RSA_PRIVATE_KEY.getPrefix().equals(RSA_PRIVATE_KEY_CACHE_NAME + "::")) {
            throw new IllegalStateException("RSA 私钥缓存名与 RedisKeyPrefix.RSA_PRIVATE_KEY 前缀不一致");
        }
    }

    private final String prefix;
    private final String description;
    private final boolean sensitive;

    RedisKeyPrefix(String prefix, String description, boolean sensitive) {
        this.prefix = prefix;
        this.description = description;
        this.sensitive = sensitive;
    }

    /**
     * 前缀拼接完整 key
     */
    public String concat(String suffix) {
        return prefix + suffix;
    }

    /**
     * 根据完整 key 反查所属前缀枚举，未命中返回 null
     */
    public static RedisKeyPrefix matchOf(String key) {
        if (key == null || key.isEmpty()) {
            return null;
        }
        for (RedisKeyPrefix item : values()) {
            if (key.startsWith(item.prefix)) {
                return item;
            }
        }
        return null;
    }
}
