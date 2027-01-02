package com.soft.common.aspect;

import com.alibaba.fastjson2.JSON;
import com.soft.common.annotation.LogIgnore;
import com.soft.common.annotation.SysLog;
import com.soft.common.config.RadishLogProperty;
import com.soft.common.enums.LogLevelEnum;
import com.soft.common.model.dto.LogDTO;
import com.soft.common.resultapi.R;
import com.soft.common.utils.CommonUtil;
import com.soft.security.util.SecurityUtil;
import eu.bitwalker.useragentutils.UserAgent;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.annotation.Order;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.InputStream;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 操作日志切面：拦截 {@link SysLog} 注解方法，组装 {@link LogDTO} 并以
 * Spring 事件发布（由各服务自行提供监听器落库，如 system 的 MessageEventListener）。
 *
 * <p>由 {@code AspectAutoConfiguration} 注册为 Bean（不依赖组件扫描），
 * 仅在消费方具备 AspectJ 时生效。</p>
 *
 * @author cyx
 */
@Slf4j
@Aspect
@Order(99)
@RequiredArgsConstructor
public class SysLogAspect {

    private final ApplicationEventPublisher eventPublisher;

    private final RadishLogProperty radishLogProperty;

    @Around("@annotation(sysLog)")
    public Object around(ProceedingJoinPoint joinPoint, SysLog sysLog) throws Throwable {
        if (!Boolean.TRUE.equals(radishLogProperty.getEnable())) {
            return joinPoint.proceed();
        }

        long start = System.currentTimeMillis();
        LogDTO logDto = new LogDTO();
        try {
            Object result = joinPoint.proceed();
            populateLogDto(joinPoint, sysLog, logDto, result, null);
            return result;
        } catch (Throwable throwable) {
            populateLogDto(joinPoint, sysLog, logDto, null, throwable);
            throw throwable;
        } finally {
            logDto.setExecutionTime(System.currentTimeMillis() - start);
            eventPublisher.publishEvent(logDto);
        }
    }

    private void populateLogDto(ProceedingJoinPoint joinPoint, SysLog sysLog, LogDTO logDto, Object result, Throwable throwable) {
        logDto.setModuleName(sysLog.module().getName());
        logDto.setOperationDesc(sysLog.value());
        logDto.setType(sysLog.type().getCode());

        HttpServletRequest servletRequest = getServletRequest();
        if (servletRequest != null) {
            logDto.setRequestMethod(servletRequest.getMethod());
            logDto.setRequestUrl(servletRequest.getRequestURI());
            logDto.setIpAddress(CommonUtil.getIp(servletRequest));

            if (sysLog.requestParam()) {
                logDto.setRequestParams(JSON.toJSONString(exclude(joinPoint)));
            }

            setBrowserInfo(logDto, servletRequest.getHeader("User-Agent"));
        }

        if (throwable == null) {
            handleResponseResult(result, logDto, sysLog.responseParam());
            if (logDto.getLogLevel() == null) {
                logDto.setLogLevel(LogLevelEnum.INFO.getCode());
            }
        } else {
            logDto.setLogLevel(LogLevelEnum.ERROR.getCode());
            logDto.setExceptionInfo(throwable.getMessage());
        }

        if (SecurityUtil.getUserInfo() != null) {
            logDto.setCreateBy(SecurityUtil.getUserInfo().getId());
            logDto.setUpdateBy(SecurityUtil.getUserInfo().getId());
        }
    }

    private void handleResponseResult(Object result, LogDTO logDto, boolean responseFlag) {
        if (result == null) {
            return;
        }

        if (result instanceof R<?> r) {
            logDto.setStatusCode(r.getCode());
            if (responseFlag) {
                logDto.setResponseResult(formatResponseData(r.getData()));
            }
            return;
        }

        if (responseFlag) {
            logDto.setResponseResult(formatResponseData(result));
        }
    }

    private String formatResponseData(Object data) {
        if (data == null) {
            return null;
        }
        if (data instanceof byte[] bytes) {
            return "[二进制数据, 长度:" + bytes.length + " bytes]";
        }
        if (data instanceof InputStream || data instanceof MultipartFile) {
            return "[流数据]";
        }
        if (data instanceof String stringData) {
            return stringData.length() > 2000 ? stringData.substring(0, 2000) + "...[截断]" : stringData;
        }
        try {
            String json = JSON.toJSONString(data);
            return json.length() > 2000 ? json.substring(0, 2000) + "...[截断]" : json;
        } catch (Exception e) {
            return "[无法序列化]";
        }
    }

    private HttpServletRequest getServletRequest() {
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        return attributes != null ? attributes.getRequest() : null;
    }

    private void setBrowserInfo(LogDTO logDto, String userAgentString) {
        if (userAgentString == null || userAgentString.isBlank()) {
            logDto.setOsBrowserInfo("Unknown");
            return;
        }
        try {
            UserAgent userAgent = UserAgent.parseUserAgentString(userAgentString);
            String osName = userAgent.getOperatingSystem().getName();
            String browserName = userAgent.getBrowser().getName();
            logDto.setOsBrowserInfo(osName + File.separator + browserName);
        } catch (Exception e) {
            logDto.setOsBrowserInfo("Unknown");
        }
    }

    /**
     * 排除
     *
     * @param joinPoint
     * @return
     */
    private List<Object> exclude(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args == null || args.length == 0) {
            return Collections.emptyList();
        }

        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        Annotation[][] parameterAnnotations = method.getParameterAnnotations();

        List<Object> filteredArgs = new ArrayList<>(args.length);
        for (int i = 0; i < args.length; i++) {
            Object arg = args[i];
            if (arg == null) {
                continue;
            }
            if (isExcludedArg(arg)) {
                continue;
            }
            if (hasLogIgnoreAnnotation(parameterAnnotations, i)) {
                continue;
            }
            filteredArgs.add(arg);
        }
        return filteredArgs;
    }

    private boolean isExcludedArg(Object arg) {
        for (Class<?> excludedType : EXCLUDED_PARAM_TYPES) {
            if (excludedType.isInstance(arg)) {
                return true;
            }
        }
        return false;
    }

    private boolean hasLogIgnoreAnnotation(Annotation[][] parameterAnnotations, int index) {
        if (parameterAnnotations == null || index < 0 || index >= parameterAnnotations.length) {
            return false;
        }
        for (Annotation annotation : parameterAnnotations[index]) {
            if (annotation.annotationType() == LogIgnore.class) {
                return true;
            }
        }
        return false;
    }

    /**
     * 参数类型黑名单
     */
    private static final Set<Class<?>> EXCLUDED_PARAM_TYPES = Set.of(
            MultipartFile.class
    );
}
