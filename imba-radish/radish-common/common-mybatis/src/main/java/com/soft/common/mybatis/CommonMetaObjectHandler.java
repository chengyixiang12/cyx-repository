package com.soft.common.mybatis;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.soft.common.constants.BaseConstant;
import com.soft.security.api.SecurityUser;
import com.soft.security.util.SecurityUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/**
 * MyBatis-Plus 审计字段自动填充处理器（原 system 的 {@code MybatisPlusConfig} 上移到公共模块）。
 *
 * <p>插入时填充 {@code createTime} / {@code createBy} / {@code updateTime} / {@code updateBy} /
 * {@code delFlag}（恒为 0），更新时填充 {@code updateTime} / {@code updateBy}；已有值不覆盖。
 * 当前操作人通过 {@link SecurityUtil#getUserInfo()} 的 {@link SecurityUser} 契约获取，
 * 不依赖任何业务模块的用户模型。</p>
 *
 * <p>第三方 ORM 实体同样会走这里，外部实体的审计字段类型可能与项目不一致
 * （如 {@code String createBy} 对 {@code Long}），因此统一走类型适配；无法安全适配时宁可跳过。</p>
 *
 * @author cyx
 */
@Slf4j
public class CommonMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        if (metaObject.hasSetter("createTime")) {
            fillValIfNullByName("createTime", LocalDateTime.now(), metaObject);
        }
        if (metaObject.hasSetter("createBy")) {
            fillValIfNullByName("createBy", getCurrentUserId(), metaObject);
        }
        if (metaObject.hasSetter("updateTime")) {
            fillValIfNullByName("updateTime", LocalDateTime.now(), metaObject);
        }
        if (metaObject.hasSetter("updateBy")) {
            fillValIfNullByName("updateBy", getCurrentUserId(), metaObject);
        }
        if (metaObject.hasSetter("delFlag")) {
            fillValIfNullByName("delFlag", BaseConstant.LogicDelete.EXIST, metaObject);
        }
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter("updateTime")) {
            setValByNameTyped("updateTime", LocalDateTime.now(), metaObject);
        }
        if (metaObject.hasSetter("updateBy")) {
            setValByNameTyped("updateBy", getCurrentUserId(), metaObject);
        }
    }

    private Long getCurrentUserId() {
        SecurityUser user = SecurityUtil.getUserInfo();
        return user == null ? null : user.getId();
    }

    /**
     * 如果提前设置了值，则不自动插入
     */
    private static void fillValIfNullByName(String fieldName, Object fieldVal, MetaObject metaObject) {
        if (fieldVal == null) {
            return;
        }
        Object userSetValue = metaObject.getValue(fieldName);
        if (userSetValue != null && !String.valueOf(userSetValue).isBlank()) {
            return;
        }
        setValByNameTyped(fieldName, fieldVal, metaObject);
    }

    /**
     * 按目标字段的实际类型适配后再填充。
     *
     * <p>本类是全局唯一的 {@link MetaObjectHandler}，第三方 ORM 实体同样会走这里。
     * 外部实体的审计字段类型可能与项目不一致（如 {@code String createBy} 对 {@code Long}），
     * 直接把本项目的 {@code Integer} / {@code LocalDateTime} / {@code Long} 塞进去会抛
     * {@code ReflectionException: argument type mismatch}。因此统一走类型适配，
     * 项目自身实体因类型本就匹配，行为保持不变；无法安全适配时宁可跳过也不阻断业务。</p>
     */
    private static void setValByNameTyped(String fieldName, Object fieldVal, MetaObject metaObject) {
        if (fieldVal == null) {
            return;
        }
        try {
            Object adapted = adaptValue(fieldVal, metaObject.getSetterType(fieldName));
            if (adapted != null) {
                metaObject.setValue(fieldName, adapted);
            }
        } catch (Exception e) {
            log.warn("自动填充字段 [{}] 失败，已跳过：{}", fieldName, e.getMessage());
        }
    }

    /**
     * 把自动填充的值转换成 setter 可接受的类型；返回 null 表示无法安全适配。
     */
    private static Object adaptValue(Object value, Class<?> targetType) {
        if (targetType == null || targetType.isInstance(value)) {
            return value;
        }
        if (targetType == String.class) {
            return String.valueOf(value);
        }
        if (value instanceof LocalDateTime dateTime) {
            if (targetType == Date.class) {
                return Date.from(dateTime.atZone(ZoneId.systemDefault()).toInstant());
            }
            if (targetType == Timestamp.class) {
                return Timestamp.valueOf(dateTime);
            }
            if (targetType == LocalDate.class) {
                return dateTime.toLocalDate();
            }
        }
        if (value instanceof Number number) {
            if (targetType == Long.class || targetType == long.class) {
                return number.longValue();
            }
            if (targetType == Integer.class || targetType == int.class) {
                return number.intValue();
            }
        }
        return null;
    }
}
