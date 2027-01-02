package com.soft.common.monitor;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.distribution.CountAtBucket;
import io.micrometer.core.instrument.distribution.HistogramSnapshot;
import lombok.extern.slf4j.Slf4j;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

/**
 * @author cyx
 * @description 指标采样器：每 30 秒从本地 Micrometer 采集资源与应用指标
 * <p>
 * http.server.requests、jvm.gc.pause 是进程启动至今的累积值，必须与上一拍做差分
 * 才能得到窗口内的 QPS / 错误率 / GC 停顿 / P95（依赖直方图桶）。
 * 采样逻辑放在 common，system 本地落库与其他服务上报共用同一套实现。
 * </p>
 * @date 2027-01-02
 */
@Slf4j
public class MetricSampler {

    /**
     * 上一拍的请求/GC 累积值，只在本类的调度线程里读写
     */
    private WindowStat prevRequest;
    private WindowStat prevGc;
    private long prevSampleNanos;

    public MetricSampleData sample(MeterRegistry meterRegistry) {
        LocalDateTime now = LocalDateTime.now();
        long nowNanos = System.nanoTime();

        MetricSampleData data = new MetricSampleData();
        data.setCollectTime(DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(now));
        fillStatic(meterRegistry, data);
        fillResource(meterRegistry, data);
        fillApplication(meterRegistry, data, nowNanos);
        return data;
    }

    private void fillStatic(MeterRegistry meterRegistry, MetricSampleData data) {
        data.setCpuCount(toInt(gauge(meterRegistry, "system.cpu.count")));
        data.setDiskTotal(diskTotal(meterRegistry));
        data.setJvmVersion(System.getProperty("java.version"));
        data.setOsName(System.getProperty("os.name"));
        data.setUptime(ManagementFactory.getRuntimeMXBean().getUptime() / 1000);
    }

    private void fillResource(MeterRegistry meterRegistry, MetricSampleData data) {
        // Micrometer 的 CPU 指标是 0~1 的比值，统一换算成百分比后再入库
        data.setCpuUsage(percent(meterRegistry, "system.cpu.usage"));
        data.setProcessCpuUsage(percent(meterRegistry, "process.cpu.usage"));

        MemoryUsage heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        MemoryUsage nonHeap = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
        data.setHeapUsed(heap.getUsed());
        data.setHeapMax(heap.getMax() > 0 ? heap.getMax() : null);
        data.setNonheapUsed(nonHeap.getUsed());

        data.setThreadsLive(toInt(gauge(meterRegistry, "jvm.threads.live")));
        data.setThreadsBlocked(toInt(gauge(meterRegistry, "jvm.threads.states", "state", "blocked")));

        data.setPoolActive(toInt(gauge(meterRegistry, "hikaricp.connections.active")));
        data.setPoolPending(toInt(gauge(meterRegistry, "hikaricp.connections.pending")));
        data.setPoolMax(toInt(gauge(meterRegistry, "hikaricp.connections.max")));

        data.setDiskFree(diskFree(meterRegistry));
    }

    private void fillApplication(MeterRegistry meterRegistry, MetricSampleData data, long nowNanos) {
        WindowStat request = readRequestWindow(meterRegistry);
        WindowStat gc = readGcWindow(meterRegistry);

        if (prevRequest == null || prevSampleNanos == 0) {
            // 第一拍只建立基线，没有可用的窗口数据
            prevRequest = request;
            prevGc = gc;
            prevSampleNanos = nowNanos;
            data.setQps(0D);
            data.setErrorRate(0D);
            data.setP95Ms(0);
            data.setGcCount(0);
            data.setGcPauseMs(0);
            return;
        }

        double elapsedSeconds = Math.max((nowNanos - prevSampleNanos) / 1_000_000_000D, 1D);

        long requestDelta = Math.max(request.count - prevRequest.count, 0);
        long errorDelta = Math.max(request.errors - prevRequest.errors, 0);

        data.setQps(round2(requestDelta / elapsedSeconds));
        data.setErrorRate(requestDelta == 0 ? 0D : round2(errorDelta * 100D / requestDelta));
        data.setP95Ms(p95(request.diffBuckets(prevRequest)));

        data.setGcCount((int) Math.max(gc.count - prevGc.count, 0));
        data.setGcPauseMs((int) Math.max(Math.round(gc.totalMs - prevGc.totalMs), 0));

        prevRequest = request;
        prevGc = gc;
        prevSampleNanos = nowNanos;
    }

    /**
     * 读取所有 http.server.requests 计时器的累积值与直方图桶
     */
    private WindowStat readRequestWindow(MeterRegistry meterRegistry) {
        long count = 0;
        long errors = 0;
        Map<Double, Double> buckets = new HashMap<>();

        for (Timer timer : meterRegistry.find("http.server.requests").timers()) {
            long timerCount = timer.count();
            count += timerCount;
            if ("SERVER_ERROR".equals(timer.getId().getTag("outcome"))) {
                errors += timerCount;
            }
            HistogramSnapshot snapshot = timer.takeSnapshot();
            CountAtBucket[] counts = snapshot.histogramCounts();
            if (counts == null) {
                continue;
            }
            for (CountAtBucket bucket : counts) {
                if (Double.isInfinite(bucket.bucket())) {
                    continue;
                }
                buckets.merge(bucket.bucket(TimeUnit.MILLISECONDS), bucket.count(), Double::sum);
            }
        }
        return new WindowStat(count, errors, 0, buckets);
    }

    /**
     * 读取所有 jvm.gc.pause 计时器的累积次数与总停顿
     */
    private WindowStat readGcWindow(MeterRegistry meterRegistry) {
        long count = 0;
        double totalMs = 0;
        for (Timer timer : meterRegistry.find("jvm.gc.pause").timers()) {
            count += timer.count();
            totalMs += timer.totalTime(TimeUnit.MILLISECONDS);
        }
        return new WindowStat(count, 0, totalMs, Map.of());
    }

    /**
     * 用窗口内的桶增量计算 P95：累计到 95% 请求落在的那个桶上界
     */
    private int p95(Map<Double, Double> bucketDelta) {
        double total = bucketDelta.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total <= 0) {
            return 0;
        }
        double target = total * 0.95;
        double cumulative = 0;
        double lastBucket = 0;
        for (Map.Entry<Double, Double> entry : new TreeMap<>(bucketDelta).entrySet()) {
            cumulative += entry.getValue();
            lastBucket = entry.getKey();
            if (cumulative >= target) {
                return (int) Math.ceil(entry.getKey());
            }
        }
        return (int) Math.ceil(lastBucket);
    }

    private Double gauge(MeterRegistry meterRegistry, String name, String... tags) {
        try {
            var search = meterRegistry.find(name);
            for (int i = 0; i + 1 < tags.length; i += 2) {
                search = search.tag(tags[i], tags[i + 1]);
            }
            Gauge gauge = search.gauge();
            return gauge == null ? null : gauge.value();
        } catch (Exception e) {
            log.debug("读取指标 {} 失败：{}", name, e.getMessage());
            return null;
        }
    }

    private long diskFree(MeterRegistry meterRegistry) {
        Collection<Gauge> gauges = meterRegistry.find("disk.free").gauges();
        double min = Double.MAX_VALUE;
        for (Gauge gauge : gauges) {
            min = Math.min(min, gauge.value());
        }
        return min == Double.MAX_VALUE ? 0L : (long) min;
    }

    private long diskTotal(MeterRegistry meterRegistry) {
        double total = 0;
        for (Gauge gauge : meterRegistry.find("disk.total").gauges()) {
            total += gauge.value();
        }
        return (long) total;
    }

    private Double round2(Double value) {
        return value == null ? null : Math.round(value * 100) / 100D;
    }

    /**
     * 读取 0~1 的比值型指标并换算成百分比（如 CPU 使用率）
     */
    private Double percent(MeterRegistry meterRegistry, String name, String... tags) {
        Double value = gauge(meterRegistry, name, tags);
        return value == null ? null : round2(value * 100D);
    }

    private Integer toInt(Double value) {
        return value == null ? null : value.intValue();
    }

    private static final class WindowStat {

        private final long count;
        private final long errors;
        private final double totalMs;
        private final Map<Double, Double> buckets;

        private WindowStat(long count, long errors, double totalMs, Map<Double, Double> buckets) {
            this.count = count;
            this.errors = errors;
            this.totalMs = totalMs;
            this.buckets = buckets;
        }

        private Map<Double, Double> diffBuckets(WindowStat previous) {
            Map<Double, Double> delta = new HashMap<>();
            for (Map.Entry<Double, Double> entry : this.buckets.entrySet()) {
                double before = previous.buckets.getOrDefault(entry.getKey(), 0D);
                double diff = entry.getValue() - before;
                if (diff > 0) {
                    delta.put(entry.getKey(), diff);
                }
            }
            return delta;
        }
    }
}
