package com.soft.sys.quartz.log;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;
import ch.qos.logback.core.Layout;
import com.soft.common.constants.QuartzConstant;
import lombok.Setter;
import org.slf4j.MDC;

import java.util.Map;

/**
 * @author cyq
 * @date 2025/11/11
 * @description
 */
@Setter
public class QuartzAppender extends AppenderBase<ILoggingEvent> {

    // 用于存储收集到的日志（每个线程独立）
    private static final ThreadLocal<StringBuilder> logCollector = new ThreadLocal<>();

    private Layout<ILoggingEvent> layout;

    @Override
    protected void append(ILoggingEvent event) {
        // 关键：检查该日志事件的 MDC 中是否包含收集标记
        Map<String, String> mdcMap = event.getMDCPropertyMap();
        if (mdcMap != null && QuartzConstant.LOG_COLLECT_ENABLE.equals(mdcMap.get(QuartzConstant.MDC_LOG_COLLECT_FLAG))) {
            StringBuilder sb = logCollector.get();
            if (sb != null && layout != null && sb.length() < QuartzConstant.MAX_COLLECTED_LOG_LENGTH) {
                String line = layout.doLayout(event);
                int remain = QuartzConstant.MAX_COLLECTED_LOG_LENGTH - sb.length();
                sb.append(line, 0, Math.min(remain, line.length()));
            }
        }
    }

    // ---------- 供外部调用的方法 ----------
    public static void startCollect() {
        MDC.put(QuartzConstant.MDC_LOG_COLLECT_FLAG, QuartzConstant.LOG_COLLECT_ENABLE);
        logCollector.set(new StringBuilder());
    }

    public static String stopAndGet() {
        MDC.remove(QuartzConstant.MDC_LOG_COLLECT_FLAG);
        StringBuilder sb = logCollector.get();
        logCollector.remove();
        return sb == null ? "" : sb.toString();
    }
}
