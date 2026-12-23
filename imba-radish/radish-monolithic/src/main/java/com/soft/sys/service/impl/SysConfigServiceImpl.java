package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.DictConstant;
import com.soft.common.enums.RedisKeyPrefix;
import com.soft.common.exception.GlobalException;
import com.soft.common.constants.SystemConfigConstant;
import com.soft.sys.entity.SysConfig;
import com.soft.sys.mapper.SysConfigMapper;
import com.soft.sys.model.request.SaveSystemConfigItemDTO;
import com.soft.sys.model.vo.SystemConfigItemVO;
import com.soft.sys.service.SysConfigService;
import com.soft.sys.service.SysDictDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 系统配置服务实现：
 * <p>配置项元数据与值均来自 {@code sys_config} 表（基础信息由 Flyway 与启动补缺维护），
 * 运行时可通过系统设置页新增、编辑、启停配置项；
 * 读取时由 Spring Cache 将结果写入 Redis（{@link RedisKeyPrefix#SYSTEM_CONFIG}），
 * 任何写操作后通过 {@link CacheEvict} 清空该缓存下的全部条目，下次读取自动回源数据库。
 * 业务常量见 {@link SystemConfigConstant}，缓存前缀见 {@link RedisKeyPrefix}，字典类型见 {@link DictConstant}。</p>
 */
@Service
@Slf4j
@CacheConfig(cacheNames = RedisKeyPrefix.SYSTEM_CONFIG_CACHE_NAME)
public class SysConfigServiceImpl extends ServiceImpl<SysConfigMapper, SysConfig> implements SysConfigService {

    private final SysDictDataService sysDictDataService;

    public SysConfigServiceImpl(SysDictDataService sysDictDataService) {
        this.sysDictDataService = sysDictDataService;
    }

    @Override
    @Cacheable(key = "'public'")
    public Map<String, String> getPublicConfigs() {
        Map<String, String> result = new LinkedHashMap<>();
        for (SysConfig config : loadActiveConfigs()) {
            String key = config.getConfigKey();
            if (Boolean.TRUE.equals(config.getPublicVisible()) && SystemConfigConstant.PUBLIC_KEYS.contains(key)) {
                result.put(key, resolveValue(config));
            }
        }
        return result;
    }

    @Override
    @Cacheable(key = "'list'")
    public List<SystemConfigItemVO> listConfigs() {
        Map<String, String> groupDict = loadGroupDict();
        List<SystemConfigItemVO> items = new ArrayList<>();
        for (SysConfig config : loadAllConfigs()) {
            SystemConfigItemVO vo = new SystemConfigItemVO();
            vo.setId(String.valueOf(config.getId()));
            vo.setStatus(config.getStatus() == null ? SystemConfigConstant.STATUS_ENABLED : config.getStatus());
            vo.setKey(config.getConfigKey());
            vo.setLabel(config.getConfigLabel());
            vo.setGroup(config.getConfigGroup());
            vo.setGroupName(groupDict.getOrDefault(config.getConfigGroup(), config.getConfigGroupName()));
            vo.setType(config.getValueType());
            vo.setValue(resolveValue(config));
            vo.setDefaultValue(config.getDefaultValue());
            vo.setRequired(Boolean.TRUE.equals(config.getRequired()));
            vo.setMaxLength(config.getMaxLength() == null ? 0 : config.getMaxLength());
            vo.setDescription(config.getDescription());
            vo.setPlaceholder(config.getPlaceholder());
            vo.setPublicVisible(Boolean.TRUE.equals(config.getPublicVisible()));
            vo.setSort(config.getSortOrder() == null ? 0 : config.getSortOrder());
            items.add(vo);
        }
        items.sort(Comparator.comparingInt(SystemConfigItemVO::getSort));
        return items;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(allEntries = true)
    public void saveConfigs(Map<String, String> values) {
        if (values == null || values.isEmpty()) {
            throw new GlobalException("配置内容不能为空");
        }
        // 按表中登记的元数据整体校验，全部通过后再写库，避免部分写入
        Map<String, SysConfig> stored = loadActiveConfigMap();
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : values.entrySet()) {
            SysConfig config = stored.get(entry.getKey());
            if (config == null) {
                throw new GlobalException("未知或已停用的配置项：" + entry.getKey());
            }
            normalized.put(entry.getKey(), normalizeAndValidate(config, entry.getValue()));
        }

        for (Map.Entry<String, String> entry : normalized.entrySet()) {
            SysConfig update = new SysConfig();
            update.setConfigValue(entry.getValue());
            this.update(update, new LambdaUpdateWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, entry.getKey()));
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    @CacheEvict(allEntries = true)
    public void saveConfigItem(SaveSystemConfigItemDTO request) {
        if (request == null) {
            throw new GlobalException("配置项内容不能为空");
        }
        String key = validateKey(request.getConfigKey());
        String groupName = resolveGroupName(request.getConfigGroup());
        request.setConfigGroupName(groupName);
        validateMetadata(request);

        if (request.getId() == null) {
            // 新增：配置键不可重复
            Long count = this.getBaseMapper().selectCount(new LambdaQueryWrapper<SysConfig>()
                    .eq(SysConfig::getConfigKey, key));
            if (count != null && count > 0) {
                throw new GlobalException("配置键已存在：" + key);
            }
            SysConfig entity = new SysConfig();
            applyMetadata(entity, request);
            String initialValue = StringUtils.hasText(request.getConfigValue())
                    ? request.getConfigValue()
                    : request.getDefaultValue();
            entity.setConfigValue(normalizeAndValidate(entity, initialValue));
            this.save(entity);
        } else {
            // 编辑：仅更新元数据，不允许改配置键与配置值
            // 优先按 ID 定位；若旧页面残留精度丢失的 ID，则按业务唯一键兜底定位
            SysConfig existing = this.getById(request.getId());
            if (existing == null) {
                existing = this.getOne(new LambdaQueryWrapper<SysConfig>()
                        .eq(SysConfig::getConfigKey, key), false);
            }
            if (existing == null) {
                throw new GlobalException("配置项不存在");
            }
            if (!key.equals(existing.getConfigKey())) {
                throw new GlobalException("配置键不允许修改");
            }
            SysConfig update = new SysConfig();
            applyMetadata(update, request);
            this.update(update, new LambdaUpdateWrapper<SysConfig>()
                    .eq(SysConfig::getId, existing.getId()));
        }
    }

    private List<SysConfig> loadAllConfigs() {
        return this.list(new LambdaQueryWrapper<SysConfig>()
                .orderByAsc(SysConfig::getSortOrder));
    }

    private List<SysConfig> loadActiveConfigs() {
        return this.list(new LambdaQueryWrapper<SysConfig>()
                .eq(SysConfig::getStatus, SystemConfigConstant.STATUS_ENABLED)
                .orderByAsc(SysConfig::getSortOrder));
    }

    private Map<String, String> loadGroupDict() {
        try {
            Map<String, String> dict = sysDictDataService.getDictDataMap(DictConstant.CONFIG_BRAND);
            return dict == null ? new LinkedHashMap<>() : dict;
        } catch (Exception e) {
            log.warn("读取系统配置分组字典 {} 失败，回退表内分组显示名", DictConstant.CONFIG_BRAND, e);
            return new LinkedHashMap<>();
        }
    }

    private String resolveGroupName(String rawGroup) {
        String group = rawGroup == null ? "" : rawGroup.trim();
        String label = loadGroupDict().get(group);
        if (!StringUtils.hasText(label)) {
            throw new GlobalException("分组编码「" + group + "」不在字典 " + DictConstant.CONFIG_BRAND
                    + " 中，请先在字典管理中添加该分组");
        }
        return label;
    }

    private Map<String, SysConfig> loadActiveConfigMap() {
        Map<String, SysConfig> map = new LinkedHashMap<>();
        for (SysConfig config : loadActiveConfigs()) {
            if (StringUtils.hasText(config.getConfigKey())) {
                map.put(config.getConfigKey(), config);
            }
        }
        return map;
    }

    private String resolveValue(SysConfig config) {
        String value = config.getConfigValue();
        return value == null ? (config.getDefaultValue() == null ? "" : config.getDefaultValue()) : value;
    }

    private String validateKey(String rawKey) {
        String key = rawKey == null ? "" : rawKey.trim();
        if (!key.matches(SystemConfigConstant.CONFIG_KEY_PATTERN)) {
            throw new GlobalException("配置键须以字母开头，仅允许字母、数字、点、下划线或短横线，最长 100 字符");
        }
        return key;
    }

    private void validateMetadata(SaveSystemConfigItemDTO request) {
        if (request.getConfigLabel().trim().length() > SystemConfigConstant.CONFIG_LABEL_MAX_LENGTH) {
            throw new GlobalException("显示名不能超过 " + SystemConfigConstant.CONFIG_LABEL_MAX_LENGTH + " 个字符");
        }
        if (request.getConfigGroup().trim().length() > SystemConfigConstant.GROUP_CODE_MAX_LENGTH
                || request.getConfigGroupName().trim().length() > SystemConfigConstant.GROUP_NAME_MAX_LENGTH) {
            throw new GlobalException("分组编码不能超过 " + SystemConfigConstant.GROUP_CODE_MAX_LENGTH
                    + " 个字符，分组显示名不能超过 " + SystemConfigConstant.GROUP_NAME_MAX_LENGTH + " 个字符");
        }
        String type = request.getValueType().trim();
        if (!SystemConfigConstant.VALUE_TYPES.contains(type)) {
            throw new GlobalException("值类型仅支持 string / number / boolean");
        }
        Integer maxLength = request.getMaxLength();
        if (maxLength != null && maxLength < 0) {
            throw new GlobalException("最大字符数不能为负数");
        }
        Integer status = request.getStatus();
        if (status != null && status != SystemConfigConstant.STATUS_ENABLED && status != SystemConfigConstant.STATUS_DISABLED) {
            throw new GlobalException("状态值不合法");
        }
        if (request.getDescription() != null && request.getDescription().length() > SystemConfigConstant.DESCRIPTION_MAX_LENGTH) {
            throw new GlobalException("配置项说明不能超过 " + SystemConfigConstant.DESCRIPTION_MAX_LENGTH + " 个字符");
        }
        if (request.getPlaceholder() != null && request.getPlaceholder().length() > SystemConfigConstant.PLACEHOLDER_MAX_LENGTH) {
            throw new GlobalException("占位提示不能超过 " + SystemConfigConstant.PLACEHOLDER_MAX_LENGTH + " 个字符");
        }
    }

    private void applyMetadata(SysConfig entity, SaveSystemConfigItemDTO request) {
        entity.setConfigKey(request.getConfigKey().trim());
        entity.setConfigLabel(request.getConfigLabel().trim());
        entity.setConfigGroup(request.getConfigGroup().trim());
        entity.setConfigGroupName(request.getConfigGroupName().trim());
        entity.setValueType(request.getValueType().trim());
        entity.setDefaultValue(request.getDefaultValue() == null ? "" : request.getDefaultValue());
        entity.setSortOrder(request.getSortOrder() == null ? 0 : request.getSortOrder());
        entity.setRequired(Boolean.TRUE.equals(request.getRequired()));
        entity.setMaxLength(request.getMaxLength() == null ? 0 : request.getMaxLength());
        entity.setPublicVisible(Boolean.TRUE.equals(request.getPublicVisible()));
        entity.setDescription(request.getDescription());
        entity.setPlaceholder(request.getPlaceholder());
        entity.setStatus(request.getStatus() == null ? SystemConfigConstant.STATUS_ENABLED : request.getStatus());
    }

    private String normalizeAndValidate(SysConfig config, String rawValue) {
        String label = StringUtils.hasText(config.getConfigLabel()) ? config.getConfigLabel() : config.getConfigKey();
        String value = rawValue == null ? "" : rawValue.trim();
        if (Boolean.TRUE.equals(config.getRequired()) && value.isEmpty()) {
            throw new GlobalException("「" + label + "」不能为空");
        }
        Integer maxLength = config.getMaxLength();
        if (maxLength != null && maxLength > 0 && value.codePointCount(0, value.length()) > maxLength) {
            throw new GlobalException("「" + label + "」长度不能超过 " + maxLength + " 个字符");
        }
        if (value.contains(SystemConfigConstant.FORBIDDEN_VALUE_LEFT)
                || value.contains(SystemConfigConstant.FORBIDDEN_VALUE_RIGHT)) {
            throw new GlobalException("「" + label + "」不能包含 < 或 > 字符");
        }
        String type = config.getValueType();
        if (SystemConfigConstant.VALUE_TYPE_NUMBER.equals(type) && !value.isEmpty()) {
            try {
                Double.parseDouble(value);
            } catch (NumberFormatException e) {
                throw new GlobalException("「" + label + "」必须为数字");
            }
        } else if (SystemConfigConstant.VALUE_TYPE_BOOLEAN.equals(type) && !value.isEmpty()
                && !SystemConfigConstant.BOOLEAN_TRUE.equals(value)
                && !SystemConfigConstant.BOOLEAN_FALSE.equals(value)) {
            throw new GlobalException("「" + label + "」必须为 true 或 false");
        }
        return value;
    }
}
