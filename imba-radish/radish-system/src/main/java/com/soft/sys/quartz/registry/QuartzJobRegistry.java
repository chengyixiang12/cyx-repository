package com.soft.sys.quartz.registry;

import com.soft.common.exception.GlobalException;
import com.soft.sys.model.vo.JobClassVO;
import com.soft.sys.quartz.annotation.QuartzJob;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.quartz.Job;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.ClassUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 定时任务执行类内存注册表（唯一真相源）。
 * 启动时只扫描 Spring 容器中的 {@link QuartzJob} 注解元数据，不实例化 Job Bean，避免循环依赖；
 * 页面下拉框与 Quartz JobKey 命名均以此为准，不依赖 Redis 等外部缓存。
 */
@Component
@Slf4j
public class QuartzJobRegistry {

    private final ApplicationContext applicationContext;

    private Map<String, Class<? extends Job>> codeJobClassMap = Map.of();

    private Map<String, String> codeNameMap = Map.of();

    private List<JobClassVO> options = List.of();

    public QuartzJobRegistry(ApplicationContext applicationContext) {
        this.applicationContext = applicationContext;
    }

    @PostConstruct
    public void init() {
        Map<String, Class<? extends Job>> codeToClass = new LinkedHashMap<>();
        Map<String, String> codeToName = new LinkedHashMap<>();
        List<JobClassVO> optionList = new ArrayList<>();

        for (String beanName : applicationContext.getBeanNamesForAnnotation(QuartzJob.class)) {
            Class<?> beanType = applicationContext.getType(beanName);
            if (beanType == null) {
                continue;
            }
            // 仅拿到 Class 元数据，不能调用 AopUtils.getTargetClass(Object)，否则返回 java.lang.Class
            Class<?> targetType = ClassUtils.getUserClass(beanType);
            QuartzJob annotation = AnnotatedElementUtils.findMergedAnnotation(targetType, QuartzJob.class);
            if (annotation == null) {
                continue;
            }
            String code = annotation.code();
            String name = annotation.name();
            if (StringUtils.isBlank(code) || StringUtils.isBlank(name)) {
                throw new IllegalStateException("定时任务执行类 " + targetType.getName() + " 的 @QuartzJob code/name 不能为空");
            }
            if (!Job.class.isAssignableFrom(targetType)) {
                throw new IllegalStateException("定时任务执行类 " + targetType.getName() + " 必须实现 org.quartz.Job");
            }
            @SuppressWarnings("unchecked")
            Class<? extends Job> jobClass = (Class<? extends Job>) targetType;
            if (codeToClass.putIfAbsent(code, jobClass) != null) {
                throw new IllegalStateException("定时任务执行类标识重复：" + code);
            }
            codeToName.put(code, name);
            optionList.add(new JobClassVO(code, name, annotation.description()));
        }

        this.codeJobClassMap = Map.copyOf(codeToClass);
        this.codeNameMap = Map.copyOf(codeToName);
        this.options = List.copyOf(optionList);
        log.info("定时任务执行类白名单已注册：{}", codeToClass.keySet());
    }

    /**
     * 校验执行类标识是否在白名单内
     */
    public void validateCode(String code) {
        if (!codeJobClassMap.containsKey(code)) {
            throw new GlobalException("未知的作业执行类：" + code);
        }
    }

    /**
     * 根据执行类标识获取受信任的 Job 类型
     */
    public Class<? extends Job> getJobClass(String code) {
        validateCode(code);
        return codeJobClassMap.get(code);
    }

    /**
     * 根据执行类标识获取展示名称，未知标识返回原值
     */
    public String getJobClassName(String code) {
        return codeNameMap.getOrDefault(code, code);
    }

    /**
     * 页面下拉选项
     */
    public List<JobClassVO> listOptions() {
        return options;
    }
}
