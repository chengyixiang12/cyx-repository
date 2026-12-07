package com.soft.sys.core.conf;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import com.soft.common.constants.BaseConstant;
import com.soft.sys.model.dto.UserDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.Charset;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

@Slf4j
@Configuration
// warm-flow 的 Mapper 接口未标注 @Mapper，必须显式纳入扫描，否则其 DaoImpl 拿不到 Mapper bean
@MapperScan({"com.soft.module.mapper", "com.soft.sys.mapper", "org.dromara.warm.flow.orm.mapper"})
public class MybatisPlusConfig implements MetaObjectHandler {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        PaginationInnerInterceptor paginationInterceptor = new PaginationInnerInterceptor();
        // 添加分页插件
        interceptor.addInnerInterceptor(paginationInterceptor);
        return interceptor;
    }

    @Override
    public void insertFill(MetaObject metaObject) {
        if (metaObject.hasSetter("createTime"))
            // 自动填充创建时间
            fillValIfNullByName("createTime", LocalDateTime.now(), metaObject);
        if (metaObject.hasSetter("createBy"))
            // 自动填充创建人
            fillValIfNullByName("createBy", getCurrentUsername(), metaObject);
        if (metaObject.hasSetter("updateTime"))
            // 自动填充更新时间
            fillValIfNullByName("updateTime", LocalDateTime.now(), metaObject);
        if (metaObject.hasSetter("updateBy"))
            // 自动填充更新人
            fillValIfNullByName("updateBy", getCurrentUsername(), metaObject);
        if (metaObject.hasSetter("delFlag"))
            // 自动填充逻辑删除
            fillValIfNullByName("delFlag", BaseConstant.LogicDelete.EXIST, metaObject);
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        if (metaObject.hasSetter("updateTime"))
            // 自动填充更新时间
            setValByNameTyped("updateTime", LocalDateTime.now(), metaObject);
        if (metaObject.hasSetter("updateBy"))
            // 自动填充更新人
            setValByNameTyped("updateBy", getCurrentUsername(), metaObject);
    }

    private Long getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()) {
            if (authentication.getPrincipal() instanceof String) {
                return null;
            }
            UserDTO userDetails = (UserDTO) authentication.getPrincipal();
            return userDetails.getId(); // 返回当前用户的用户名
        }
        return null; // 或者返回一个默认值
    }

    /**
     * 如果提前设置了值，则不自动插入
     *
     * @param fieldName
     * @param fieldVal
     * @param metaObject
     */
    private static void fillValIfNullByName(String fieldName, Object fieldVal, MetaObject metaObject) {
        if (fieldVal == null) {
            return;
        }
        Object userSetValue = metaObject.getValue(fieldName);
        String setValueStr = StrUtil.str(userSetValue, Charset.defaultCharset());
        if (StrUtil.isNotBlank(setValueStr)) {
            return;
        }
        setValByNameTyped(fieldName, fieldVal, metaObject);
    }

    /**
     * 按目标字段的实际类型适配后再填充。
     *
     * <p>本类是全局唯一的 {@link MetaObjectHandler}，第三方 ORM 实体同样会走这里。
     * warm-flow 的 Flow* 实体审计字段是 {@code String delFlag} / {@code java.util.Date createTime}
     * / {@code String createBy}，却标注了 {@code @TableField(fill = INSERT)}；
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
