package com.soft.sys.controller;

import com.soft.common.constants.GatewayIdentityConstant;
import com.soft.common.constants.MonitorConstant;
import com.soft.common.monitor.MetricSampleData;
import com.soft.common.resultapi.R;
import com.soft.sys.model.vo.ComponentOverviewVO;
import com.soft.sys.model.vo.MetricOverviewVO;
import com.soft.sys.model.vo.TrendSeriesVO;
import com.soft.sys.monitor.MetricReportService;
import com.soft.sys.service.MonitorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * @author cyx
 * @description 系统监控（多模块统一汇聚）
 * @date 2026-11-05
 */
@RestController
@RequestMapping(value = "/actuator")
@Slf4j
@Validated
@Tag(name = "监控")
@RequiredArgsConstructor
public class SysActuatorController {

    private final MonitorService monitorService;
    private final MetricReportService metricReportService;

    @Value("${radish.monitor.report.token:}")
    private String reportToken;

    @GetMapping(value = "/overview")
    @Operation(summary = "实时总览（读内存快照，不查库）")
    public R<MetricOverviewVO> overview(
            @RequestParam(value = "service", required = false) String service,
            @RequestParam(value = "instance", required = false) String instance) {
        return R.ok(monitorService.getOverview(service, instance));
    }

    @GetMapping(value = "/trend")
    @Operation(summary = "指标趋势，按时间范围自动选择原始或聚合数据")
    public R<List<TrendSeriesVO>> trend(
            @Parameter(description = "时间范围：15m/1h/6h/1d/7d/30d", in = ParameterIn.QUERY)
            @RequestParam(value = "range", required = false, defaultValue = "15m") String range,
            @RequestParam(value = "metrics", required = false) String metrics,
            @RequestParam(value = "service", required = false) String service,
            @RequestParam(value = "instance", required = false) String instance) {
        return R.ok(monitorService.getTrend(range, metrics, service, instance));
    }

    @GetMapping(value = "/services")
    @Operation(summary = "有监控数据的服务列表")
    public R<List<String>> services() {
        return R.ok(monitorService.getServices());
    }

    @GetMapping(value = "/instances")
    @Operation(summary = "指定服务的实例列表")
    public R<List<String>> instances(@RequestParam(value = "service", required = false) String service) {
        return R.ok(monitorService.getInstances(service));
    }

    @GetMapping(value = "/components")
    @Operation(summary = "组件当前状态与最近的状态变更")
    public R<ComponentOverviewVO> components() {
        return R.ok(monitorService.getComponents());
    }

    /**
     * 内部端点：接收其他服务上报的指标样本，不经过网关对外暴露
     */
    @PostMapping(value = "/collect")
    @Operation(summary = "接收其他服务上报的指标样本")
    public ResponseEntity<Void> collect(
            @RequestHeader(value = MonitorConstant.REPORT_TOKEN_HEADER, required = false) String token,
            @RequestHeader(value = GatewayIdentityConstant.HEADER_USER_ID, required = false) String userId,
            @RequestHeader(value = GatewayIdentityConstant.HEADER_USER_NAME, required = false) String userName,
            @RequestBody MetricSampleData data) {
        boolean tokenConfigured = reportToken != null && !reportToken.isBlank();
        // 返回 403 而非 R.fail(200)，让声明式 RestClient 能感知鉴权失败并记日志
        if (tokenConfigured && !reportToken.equals(token)) {
            log.warn("监控上报令牌无效，已拒绝");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        // 未配置令牌时，只接受服务间直连上报，拒绝经网关转发的用户请求
        if (!tokenConfigured && ((userId != null && !userId.isBlank()) || (userName != null && !userName.isBlank()))) {
            log.warn("监控上报未配置令牌，已拒绝网关转发请求");
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        metricReportService.ingest(data);
        return ResponseEntity.ok().build();
    }
}
