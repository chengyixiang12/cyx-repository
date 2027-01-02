package com.soft.sys.monitor;

import com.soft.common.constants.MonitorConstant;
import com.soft.sys.model.vo.MetricOverviewVO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author cyx
 * @description 各服务最新一次采样的内存快照
 * <p>
 * “当前值”这类数据不需要查库：各服务每 30 秒上报一次，接口直接读内存。
 * 按 serviceName + instanceId 隔离，支持按服务与实例查询。
 * </p>
 * @date 2026-11-05
 */
@Component
public class MetricSnapshotHolder {

    private final Map<String, MetricOverviewVO> snapshots = new ConcurrentHashMap<>();

    /**
     * 获取指定服务和实例的最新快照；instanceId 为空时返回该服务最新一拍，
     * serviceName 为空时兼容旧调用返回 radish-system 的快照。
     */
    public MetricOverviewVO current(String serviceName, String instanceId) {
        String service = (serviceName == null || serviceName.isBlank())
                ? MonitorConstant.SYSTEM_SERVICE_NAME : serviceName.trim();

        MetricOverviewVO snapshot;
        if (instanceId != null && !instanceId.isBlank()) {
            snapshot = snapshots.get(key(service, instanceId.trim()));
        } else {
            snapshot = snapshots.values().stream()
                    .filter(vo -> service.equals(vo.getServiceName()))
                    .max(Comparator.comparing(vo -> vo.getSampleTime() == null
                            ? LocalDateTime.MIN : vo.getSampleTime()))
                    .orElse(null);
        }
        return snapshot == null ? emptySnapshot(service, instanceId) : snapshot;
    }

    public void update(MetricOverviewVO overview) {
        snapshots.put(key(overview.getServiceName(), overview.getInstanceId()), overview);
    }

    /**
     * 当前有快照的服务名列表
     */
    public List<String> services() {
        return snapshots.values().stream()
                .map(MetricOverviewVO::getServiceName)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * 指定服务的实例列表
     */
    public List<String> instances(String serviceName) {
        return snapshots.values().stream()
                .filter(vo -> serviceName.equals(vo.getServiceName()))
                .map(MetricOverviewVO::getInstanceId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList();
    }

    private String key(String serviceName, String instanceId) {
        return serviceName + "@" + (instanceId == null ? MonitorConstant.DEFAULT_INSTANCE_ID : instanceId);
    }

    private MetricOverviewVO emptySnapshot(String serviceName, String instanceId) {
        MetricOverviewVO snapshot = new MetricOverviewVO();
        snapshot.setServiceName(serviceName);
        snapshot.setInstanceId(instanceId == null ? MonitorConstant.DEFAULT_INSTANCE_ID : instanceId);
        snapshot.setSampleTime(LocalDateTime.now());
        return snapshot;
    }
}
