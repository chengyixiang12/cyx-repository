package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysRole;
import com.soft.sys.entity.SysUser;
import com.soft.sys.entity.SysUserRole;
import com.soft.sys.entity.WfInstance;
import com.soft.sys.entity.WfProcess;
import com.soft.sys.mapper.WfInstanceMapper;
import com.soft.sys.mapper.WfProcessMapper;
import com.soft.sys.model.request.EditProcessDTO;
import com.soft.sys.model.request.GetProcessesDTO;
import com.soft.sys.model.request.ImportProcessDefDTO;
import com.soft.sys.model.request.SaveProcessDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.WfListenerOptionVO;
import com.soft.sys.model.vo.WfProcessOptionVO;
import com.soft.sys.model.vo.WfProcessVO;
import com.soft.sys.model.vo.WfUserOptionVO;
import com.soft.sys.service.SysRoleService;
import com.soft.sys.service.SysUserRoleService;
import com.soft.sys.service.SysUsersService;
import com.soft.sys.service.WfProcessService;
import com.soft.common.workflow.ProcessEngineGateway;
import com.soft.sys.workflow.listener.FlowEventListenerInvoker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 流程目录：业务元数据落在 wf_process；引擎版本/发布状态一律通过
 * {@link ProcessEngineGateway} 只读投影，不在本表复制，避免双写不一致。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WfProcessServiceImpl implements WfProcessService {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final WfProcessMapper wfProcessMapper;

    private final WfInstanceMapper wfInstanceMapper;

    private final ProcessEngineGateway engineGateway;

    private final FlowEventListenerInvoker listenerInvoker;

    private final SysRoleService sysRoleService;

    private final SysUserRoleService sysUserRoleService;

    private final SysUsersService sysUsersService;

    @Override
    public PageVO<WfProcessVO> getProcesses(GetProcessesDTO request) {
        String keyword = StringUtils.trimToEmpty(request.getKeyword());
        LambdaQueryWrapper<WfProcess> wrapper = new LambdaQueryWrapper<WfProcess>()
                .and(StringUtils.isNotBlank(keyword), q -> q
                        .like(WfProcess::getProcessKey, keyword)
                        .or().like(WfProcess::getProcessName, keyword)
                        .or().like(WfProcess::getDescription, keyword))
                .eq(StringUtils.isNotBlank(request.getCategory()), WfProcess::getCategory, request.getCategory())
                .eq(request.getStatus() != null, WfProcess::getStatus, request.getStatus())
                .orderByAsc(WfProcess::getSortOrder)
                .orderByDesc(WfProcess::getCreateTime);
        Page<WfProcess> page = wfProcessMapper.selectPage(
                new Page<>(request.getPageNum(), request.getPageSize()), wrapper);
        Map<String, ProcessEngineGateway.EngineDefinitionView> views = loadViews(page.getRecords());
        List<WfProcessVO> records = page.getRecords().stream()
                .map(entity -> toVo(entity, views.get(entity.getProcessKey())))
                .collect(Collectors.toList());
        return new PageVO<>(records, page.getTotal());
    }

    @Override
    public WfProcessVO getProcess(Long id) {
        WfProcess entity = wfProcessMapper.selectById(id);
        if (entity == null) {
            throw new GlobalException("流程目录记录不存在");
        }
        return toVo(entity, engineGateway.view(entity.getProcessKey()));
    }

    @Override
    public List<WfProcessOptionVO> getOptions() {
        List<WfProcess> list = wfProcessMapper.selectList(new LambdaQueryWrapper<WfProcess>()
                .eq(WfProcess::getStatus, 1)
                .orderByAsc(WfProcess::getSortOrder)
                .orderByAsc(WfProcess::getProcessKey));
        if (list.isEmpty()) {
            return Collections.emptyList();
        }
        return list.stream()
                // 只列出引擎里确实已发布的流程，根治「选得到却发不起」
                .filter(item -> engineGateway.isPublished(item.getProcessKey()))
                .map(item -> {
                    WfProcessOptionVO vo = new WfProcessOptionVO();
                    BeanUtils.copyProperties(item, vo);
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveProcess(SaveProcessDTO request) {
        Long exists = wfProcessMapper.selectCount(new LambdaQueryWrapper<WfProcess>()
                .eq(WfProcess::getProcessKey, request.getProcessKey()));
        if (exists != null && exists > 0) {
            throw new GlobalException("流程编码已存在：" + request.getProcessKey());
        }
        WfProcess entity = new WfProcess();
        BeanUtils.copyProperties(request, entity);
        applyDefaults(entity);
        wfProcessMapper.insert(entity);

        // 新增时直接把默认两级串行定义建好并发布，页面保存完即可发起
        if (!Boolean.FALSE.equals(request.getCreateDefaultDefinition())
                && !engineGateway.isPublished(request.getProcessKey())) {
            if (!engineGateway.ensurePublished(request.getProcessKey(), request.getProcessName())) {
                throw new GlobalException("默认流程定义创建/发布未成功，请检查引擎日志");
            }
        }
    }

    @Override
    public void editProcess(EditProcessDTO request) {
        WfProcess existing = wfProcessMapper.selectById(request.getId());
        if (existing == null) {
            throw new GlobalException("流程目录记录不存在");
        }
        WfProcess entity = new WfProcess();
        BeanUtils.copyProperties(request, entity);
        // 编码不可改：wf_instance / wf_flow_definition 都靠它关联历史实例
        entity.setProcessKey(null);
        wfProcessMapper.updateById(entity);
    }

    @Override
    public void deleteProcess(Long id) {
        WfProcess entity = wfProcessMapper.selectById(id);
        if (entity == null) {
            throw new GlobalException("流程目录记录不存在");
        }
        if (countRunning(entity.getProcessKey()) > 0) {
            throw new GlobalException("该流程存在运行中的实例，不能删除；可先停用");
        }
        // 只删业务目录行；引擎定义与版本链保留，避免误删历史流程定义
        wfProcessMapper.deleteById(id);
    }

    @Override
    public void toggleStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new GlobalException("状态只能是 0 或 1");
        }
        if (wfProcessMapper.selectById(id) == null) {
            throw new GlobalException("流程目录记录不存在");
        }
        WfProcess entity = new WfProcess();
        entity.setId(id);
        entity.setStatus(status);
        wfProcessMapper.updateById(entity);
    }

    @Override
    public void publish(String processKey) {
        WfProcess entity = requireByKey(processKey);
        if (engineGateway.view(processKey) == null) {
            engineGateway.ensurePublished(processKey, entity.getProcessName());
            return;
        }
        if (!engineGateway.publishLatest(processKey)) {
            throw new GlobalException("流程定义发布失败，请检查定义是否已完成绘制");
        }
    }

    @Override
    public void unpublish(String processKey) {
        requireByKey(processKey);
        if (countRunning(processKey) > 0) {
            throw new GlobalException("该流程存在运行中的实例，不能取消发布");
        }
        if (!engineGateway.unpublish(processKey)) {
            throw new GlobalException("取消发布失败，请检查引擎日志");
        }
    }

    @Override
    public void copyDefinition(String processKey) {
        requireByKey(processKey);
        if (!engineGateway.copy(processKey)) {
            throw new GlobalException("复制流程定义失败");
        }
    }

    @Override
    public String exportDefinition(String processKey) {
        requireByKey(processKey);
        return engineGateway.exportJson(processKey);
    }

    @Override
    public String getDesignDefinitionId(String processKey) {
        WfProcess entity = requireByKey(processKey);
        Long definitionId = engineGateway.latestDefinitionId(processKey);
        if (definitionId == null) {
            // 目录里有、引擎里还没有（历史数据或引擎表刚初始化）时补一份默认定义再设计，
            // 否则设计器拿到空 id 只能新建，容易与目录里的 flowCode 脱钩
            engineGateway.ensurePublished(processKey, entity.getProcessName());
            definitionId = engineGateway.latestDefinitionId(processKey);
        }
        if (definitionId == null) {
            throw new GlobalException("流程[" + processKey + "]无法初始化流程定义，请检查引擎日志");
        }
        return String.valueOf(definitionId);
    }

    @Override
    public String getDesignerDsl(String processKey) {
        requireByKey(processKey);
        // 复用 getDesignDefinitionId 的补齐逻辑：没有定义先补一份默认定义
        getDesignDefinitionId(processKey);
        return engineGateway.latestJson(processKey);
    }

    @Override
    public void importDefinition(ImportProcessDefDTO request) {
        WfProcess entity = requireByKey(request.getProcessKey());
        engineGateway.importJson(entity.getProcessKey(), entity.getProcessName(), request.getDefinitionJson());
        // 导入只生成新版本，需再点「发布」才会生效
    }

    @Override
    public List<WfListenerOptionVO> getListenerOptions() {
        return listenerInvoker.available().stream()
                .map(bean -> {
                    WfListenerOptionVO option = new WfListenerOptionVO();
                    option.setName(bean.name());
                    option.setDescription(bean.description());
                    return option;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<WfUserOptionVO> getRoleUserOptions(String roleCode) {
        if (StringUtils.isBlank(roleCode)) {
            return Collections.emptyList();
        }
        SysRole role = sysRoleService.lambdaQuery().eq(SysRole::getCode, roleCode).one();
        if (role == null || role.getId() == null) {
            return Collections.emptyList();
        }
        List<SysUserRole> relations = sysUserRoleService.lambdaQuery()
                .eq(SysUserRole::getRoleId, role.getId()).list();
        List<WfUserOptionVO> options = new ArrayList<>();
        for (SysUserRole relation : relations) {
            SysUser user = sysUsersService.getById(relation.getUserId());
            if (user != null && Boolean.TRUE.equals(user.getEnabled())) {
                WfUserOptionVO option = new WfUserOptionVO();
                option.setId(String.valueOf(user.getId()));
                option.setNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
                options.add(option);
            }
        }
        return options;
    }

    private WfProcess requireByKey(String processKey) {
        WfProcess entity = wfProcessMapper.selectOne(new LambdaQueryWrapper<WfProcess>()
                .eq(WfProcess::getProcessKey, processKey)
                .last("LIMIT 1"));
        if (entity == null) {
            throw new GlobalException("流程目录中没有该流程：" + processKey);
        }
        return entity;
    }

    private long countRunning(String processKey) {
        Long count = wfInstanceMapper.selectCount(new LambdaQueryWrapper<WfInstance>()
                .eq(WfInstance::getProcessKey, processKey)
                .eq(WfInstance::getStatus, 1));
        return count == null ? 0L : count;
    }

    /** 列表按 flowCode 聚合查询一次，避免每行单独查引擎（同页重复编码也只查一次） */
    private Map<String, ProcessEngineGateway.EngineDefinitionView> loadViews(List<WfProcess> list) {
        if (list.isEmpty()) {
            return Collections.emptyMap();
        }
        // 手工 put：Collectors.toMap 不接受 null value，而「引擎里没有定义」正是合法结果
        Map<String, ProcessEngineGateway.EngineDefinitionView> views = new HashMap<>();
        list.stream()
                .map(WfProcess::getProcessKey)
                .distinct()
                .forEach(key -> views.put(key, engineGateway.view(key)));
        return views;
    }

    private WfProcessVO toVo(WfProcess entity, ProcessEngineGateway.EngineDefinitionView view) {
        WfProcessVO vo = new WfProcessVO();
        BeanUtils.copyProperties(entity, vo, "id", "createTime");
        vo.setId(entity.getId() == null ? null : String.valueOf(entity.getId()));
        vo.setCreateTime(entity.getCreateTime() == null ? null : entity.getCreateTime().format(TIME_FORMAT));
        vo.setRunningInstanceCount(countRunning(entity.getProcessKey()));

        if (view != null) {
            vo.setEngineDefinitionId(view.getDefinitionId() == null ? null : String.valueOf(view.getDefinitionId()));
            vo.setEngineVersion(view.getVersion());
            vo.setEnginePublishStatus(view.getPublishStatus());
            vo.setEngineActivityStatus(view.getActivityStatus());
            vo.setEngineNodeCount(view.getNodeCount());
        }
        boolean published = view != null && Integer.valueOf(1).equals(view.getPublishStatus())
                && (view.getActivityStatus() == null || Integer.valueOf(1).equals(view.getActivityStatus()));
        vo.setStartable(Integer.valueOf(1).equals(entity.getStatus()) && published);
        return vo;
    }

    private void applyDefaults(WfProcess entity) {
        if (entity.getSortOrder() == null) {
            entity.setSortOrder(0);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (StringUtils.isBlank(entity.getBusinessKeyRequired())) {
            entity.setBusinessKeyRequired("N");
        }
        if (StringUtils.isBlank(entity.getStartPermission())) {
            entity.setStartPermission("sys_workflow_start");
        }
    }
}
