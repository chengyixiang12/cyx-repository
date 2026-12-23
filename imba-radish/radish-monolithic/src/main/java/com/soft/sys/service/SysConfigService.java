package com.soft.sys.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.soft.sys.entity.SysConfig;
import com.soft.sys.model.request.SaveSystemConfigItemDTO;
import com.soft.sys.model.vo.SystemConfigItemVO;

import java.util.List;
import java.util.Map;

/**
 * 系统配置服务
 */
public interface SysConfigService extends IService<SysConfig> {

    /**
     * 获取公开配置（仅注册表中标记为公开的配置项，缺失值用默认值兜底）
     */
    Map<String, String> getPublicConfigs();

    /**
     * 获取全部配置项（含元数据与当前值，含停用项），供系统设置页渲染表单
     */
    List<SystemConfigItemVO> listConfigs();

    /**
     * 批量保存配置值：先整体校验，全部通过后落库并清空系统配置缓存
     */
    void saveConfigs(Map<String, String> values);

    /**
     * 新增或编辑配置项（含元数据），保存后清空系统配置缓存
     */
    void saveConfigItem(SaveSystemConfigItemDTO request);
}
