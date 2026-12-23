package com.soft.sys.core.listener;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.constants.SystemConfigConstant;
import com.soft.sys.entity.SysConfig;
import com.soft.sys.service.SysConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

/**
 * 系统配置「基础信息」启动校验与初始化：
 * <p>每次启动时按 config_key 逐条校验数据库，已存在则跳过，不存在则按
 * {@link SystemConfigConstant#DEFAULT_BRAND_CONFIGS} 补齐；
 * 不会覆盖用户在系统设置页修改过的值。仅在有实际新增时清空系统配置缓存。
 * 表结构由 Flyway 维护，本监听器只负责基础信息数据兜底，失败仅记日志不阻塞启动。</p>
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class SystemConfigInitializer implements ApplicationRunner {

    private final SysConfigService sysConfigService;
    private final CacheManager cacheManager;

    @Override
    public void run(ApplicationArguments args) {
        try {
            int inserted = 0;
            for (SystemConfigConstant.DefaultConfig definition : SystemConfigConstant.DEFAULT_BRAND_CONFIGS) {
                Long count = sysConfigService.getBaseMapper().selectCount(new LambdaQueryWrapper<SysConfig>()
                        .eq(SysConfig::getConfigKey, definition.key()));
                if (count != null && count > 0) {
                    continue;
                }
                sysConfigService.save(toEntity(definition));
                inserted++;
            }
            if (inserted > 0) {
                Cache cache = cacheManager.getCache(RedisKeyPrefix.SYSTEM_CONFIG_CACHE_NAME);
                if (cache != null) {
                    cache.clear();
                }
                log.info("系统配置基础信息初始化完成：新增 {} 条，已清空 {} 缓存",
                        inserted, RedisKeyPrefix.SYSTEM_CONFIG_CACHE_NAME);
            } else {
                log.info("系统配置基础信息已存在，跳过初始化");
            }
        } catch (Exception e) {
            log.error("系统配置启动校验失败（不影响服务启动）", e);
        }
    }

    private SysConfig toEntity(SystemConfigConstant.DefaultConfig definition) {
        SysConfig config = new SysConfig();
        config.setConfigKey(definition.key());
        config.setConfigValue(definition.value());
        config.setConfigLabel(definition.label());
        config.setConfigGroup(SystemConfigConstant.DEFAULT_GROUP_CODE);
        config.setConfigGroupName(SystemConfigConstant.DEFAULT_GROUP_NAME);
        config.setValueType(SystemConfigConstant.VALUE_TYPE_STRING);
        config.setDefaultValue(definition.defaultValue());
        config.setSortOrder(definition.sortOrder());
        config.setRequired(definition.required());
        config.setMaxLength(definition.maxLength());
        config.setPublicVisible(definition.publicVisible());
        config.setDescription(definition.description());
        config.setPlaceholder(definition.placeholder());
        config.setStatus(SystemConfigConstant.STATUS_ENABLED);
        return config;
    }
}
