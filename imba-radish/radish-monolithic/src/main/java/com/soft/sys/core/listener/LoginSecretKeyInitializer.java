package com.soft.sys.core.listener;

import com.soft.sys.service.SecretKeyService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 登录密码密钥启动校验与初始化：
 * <p>快照不再内置 sys_secret_key 数据（避免真实私钥进入仓库），因此每次启动时检查
 * 是否存在可用的登录密码 RSA 密钥，缺失时由 {@link SecretKeyService#ensureLoginKeyExists()}
 * 自动生成一枚。已存在时不覆盖用户自行生成的密钥；失败仅记日志不阻塞启动。</p>
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class LoginSecretKeyInitializer implements ApplicationRunner {

    private final SecretKeyService secretKeyService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            secretKeyService.ensureLoginKeyExists();
        } catch (Exception e) {
            log.error("登录密钥启动校验失败（不影响服务启动，但登录密码加解密可能不可用）", e);
        }
    }
}
