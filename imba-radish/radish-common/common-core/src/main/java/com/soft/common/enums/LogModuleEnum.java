package com.soft.common.enums;

import lombok.Getter;

/**
 * @auther cyx
 *  日志模块枚举
 * @date 2024/11/24 20:28
 **/
@Getter
public enum LogModuleEnum {

    DEFAULT("默认"),
    AUTHORIZATION("鉴权"),
    MESSAGE_QUEUE("消息队列"),
    DEPT("部门"),
    REGION("行政区划"),
    DICT_DATA("字典数据"),
    DICT_TYPE("字典类型"),
    FILE("文件"),
    LOG("日志"),
    MENU("菜单"),
    PERMISSION("权限"),
    ROLE("角色"),
    USER("用户"),
    SECRET_KEY("密钥"),
    ANNOUNCEMENT("公告"),
    SYSTEM_CONFIG("系统配置"),
    WORKFLOW("工作流"),
    ;

    private final String name;

    LogModuleEnum(String name) {
        this.name = name;
    }
}
