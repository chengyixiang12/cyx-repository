package com.soft.sys.workflow.warm;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.soft.common.exception.GlobalException;
import com.soft.sys.workflow.ProcessEngineGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.warm.flow.core.entity.Definition;
import org.dromara.warm.flow.core.service.DefService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;

/**
 * warm-flow 引擎网关：流程目录页唯一允许触碰引擎定义的入口。
 *
 * <p>只通过 {@code DefService} 的公开 API 操作，不直接写 flow_* 表；
 * 一个 flowCode 可能有多条版本记录，因此始终以「已发布」优先、否则取 id 最大的一条。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "radish.workflow", name = "engine", havingValue = "warm")
public class WarmProcessEngineGateway implements ProcessEngineGateway {

    private final DefService defService;

    @Value("classpath:warmflow/serial-approval.json")
    private Resource definitionResource;

    @Override
    public String getName() {
        return "warm";
    }

    @Override
    public boolean isAvailable() {
        return true;
    }

    @Override
    public boolean isPublished(String flowCode) {
        try {
            return defService.getPublishByFlowCode(flowCode) != null;
        } catch (Exception e) {
            log.warn("查询流程定义发布状态失败：{}", flowCode, e);
            return false;
        }
    }

    @Override
    public EngineDefinitionView view(String flowCode) {
        Definition definition = published(flowCode);
        if (definition == null) {
            definition = latest(flowCode);
        }
        if (definition == null) {
            return null;
        }
        EngineDefinitionView view = new EngineDefinitionView();
        view.setDefinitionId(definition.getId());
        view.setFlowCode(definition.getFlowCode());
        view.setFlowName(definition.getFlowName());
        view.setVersion(definition.getVersion());
        view.setPublishStatus(definition.getIsPublish());
        view.setActivityStatus(definition.getActivityStatus());
        view.setCategory(definition.getCategory());
        view.setFormPath(definition.getFormPath());
        try {
            String json = defService.exportJson(definition.getId());
            JSONArray nodes = JSON.parseObject(json).getJSONArray("nodeList");
            view.setNodeCount(nodes == null ? 0 : nodes.size());
        } catch (Exception e) {
            // 节点数只是展示项，导出失败不影响列表
            log.debug("读取流程定义[{}]节点数失败：{}", flowCode, e.toString());
        }
        return view;
    }

    @Override
    public boolean ensurePublished(String flowCode, String flowName) {
        if (isPublished(flowCode)) {
            return true;
        }
        Definition existing = latest(flowCode);
        if (existing != null && existing.getId() != null) {
            return defService.publish(existing.getId());
        }
        try {
            String template = new String(definitionResource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            JSONObject json = JSON.parseObject(template);
            json.put("flowCode", flowCode);
            json.put("flowName", flowName == null || flowName.isBlank() ? flowCode : flowName);
            Definition definition = defService.importJson(json.toJSONString());
            return definition != null && definition.getId() != null && defService.publish(definition.getId());
        } catch (Exception e) {
            throw new GlobalException("创建默认流程定义失败：" + e.getMessage(), e);
        }
    }

    @Override
    public boolean publishLatest(String flowCode) {
        Definition definition = latest(flowCode);
        if (definition == null || definition.getId() == null) {
            throw new GlobalException("流程[" + flowCode + "]在引擎中没有可发布的定义");
        }
        return defService.publish(definition.getId());
    }

    @Override
    public boolean unpublish(String flowCode) {
        Definition definition = published(flowCode);
        if (definition == null) {
            throw new GlobalException("流程[" + flowCode + "]没有已发布的定义");
        }
        return defService.unPublish(definition.getId());
    }

    @Override
    public boolean copy(String flowCode) {
        Definition definition = current(flowCode);
        return defService.copyDef(definition.getId());
    }

    @Override
    public String exportJson(String flowCode) {
        Definition definition = current(flowCode);
        String json = defService.exportJson(definition.getId());
        if (json == null || json.isBlank()) {
            throw new GlobalException("流程[" + flowCode + "]没有可导出的流程定义");
        }
        return json;
    }

    @Override
    public String importJson(String flowCode, String flowName, String definitionJson) {
        try {
            JSONObject json = JSON.parseObject(definitionJson);
            // 定义以目录为准，防止导入的 JSON 把 flowCode 改成别的流程
            json.put("flowCode", flowCode);
            json.put("flowName", flowName);
            Definition definition = defService.importJson(json.toJSONString());
            if (definition == null || definition.getId() == null) {
                throw new GlobalException("流程定义导入未返回有效主键");
            }
            return String.valueOf(definition.getId());
        } catch (GlobalException e) {
            throw e;
        } catch (Exception e) {
            throw new GlobalException("流程定义 JSON 解析或导入失败：" + e.getMessage(), e);
        }
    }

    private Definition current(String flowCode) {
        Definition definition = published(flowCode);
        if (definition == null) {
            definition = latest(flowCode);
        }
        if (definition == null || definition.getId() == null) {
            throw new GlobalException("流程[" + flowCode + "]在引擎中没有对应的定义");
        }
        return definition;
    }

    private Definition published(String flowCode) {
        try {
            return defService.getPublishByFlowCode(flowCode);
        } catch (Exception e) {
            log.warn("查询已发布流程定义失败：{}", flowCode, e);
            return null;
        }
    }

    private Definition latest(String flowCode) {
        try {
            List<Definition> list = defService.getByFlowCode(flowCode);
            if (list == null || list.isEmpty()) {
                return null;
            }
            return list.stream()
                    .filter(item -> item.getId() != null)
                    .max(Comparator.comparing(Definition::getId))
                    .orElse(null);
        } catch (Exception e) {
            log.warn("查询流程定义版本列表失败：{}", flowCode, e);
            return null;
        }
    }
}
