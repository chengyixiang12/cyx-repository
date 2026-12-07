package com.soft.sys.workflow.warm;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.soft.sys.entity.WfProcess;
import com.soft.sys.mapper.WfProcessMapper;
import com.soft.sys.workflow.ProcessEngineGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动兜底：为「流程目录中已启用、但引擎里还没有已发布定义」的流程补齐默认定义。
 *
 * <p>V10 起流程目录的事实源是 {@code wf_process}（不再是 workflow_process 字典），
 * 正常路径由管理页「新增/发布」显式驱动；这里只负责历史数据与迁移项的兜底，
 * 单项失败不影响其它流程，整体失败也不阻断启动。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "radish.workflow", name = "engine", havingValue = "warm")
public class WarmFlowDefinitionInitializer implements ApplicationRunner {

    private final WfProcessMapper wfProcessMapper;

    private final ProcessEngineGateway engineGateway;

    @Override
    public void run(ApplicationArguments args) {
        List<WfProcess> processes;
        try {
            processes = wfProcessMapper.selectList(new LambdaQueryWrapper<WfProcess>()
                    .eq(WfProcess::getStatus, 1)
                    .orderByAsc(WfProcess::getSortOrder));
        } catch (Exception e) {
            log.warn("读取流程目录失败，跳过默认定义补齐（请确认已执行 V9__warm_flow.sql 与 V10__wf_process.sql）", e);
            return;
        }
        if (processes.isEmpty()) {
            log.warn("流程目录为空，跳过默认定义补齐；请先在「流程定义」页面新增流程");
            return;
        }
        for (WfProcess process : processes) {
            String flowCode = process.getProcessKey();
            try {
                if (engineGateway.isPublished(flowCode)) {
                    continue;
                }
                if (engineGateway.ensurePublished(flowCode, process.getProcessName())) {
                    log.info("warm-flow 已补齐默认串行流程定义：{} ({})", flowCode, process.getProcessName());
                } else {
                    log.warn("warm-flow 流程定义[{}]补齐未成功，请检查引擎日志", flowCode);
                }
            } catch (Exception e) {
                log.warn("warm-flow 流程定义[{}]补齐失败：{}", flowCode, e.toString(), e);
            }
        }
    }
}
