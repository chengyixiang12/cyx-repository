package com.test;

import com.soft.common.utils.AESUtil;
import org.junit.jupiter.api.Test;

/**
 * AES 工具类测试：AESUtil 已改为静态工具，.env 也改由 Spring 配置加载，
 * 无需再启动 Spring 上下文或注册 EnvLoaderHandler。
 *
 * @author cyx
 * @date 2026-07-20
 */
public class AESTest {

    @Test
    public void test() throws Exception {
        String encrypted = AESUtil.encrypt("20270131235959", "aF04kx0MtzBhkHmtGqLcCw==");
        System.out.println("加密后：" + encrypted);
        System.out.println("解密后：" + AESUtil.decrypt(encrypted, "aF04kx0MtzBhkHmtGqLcCw=="));
    }
}
