package com.soft.common.workflow;

import lombok.Data;

/**
 * 流程定义管理页与底层引擎之间的窄接口。
 *
 * <p>门面只认 flowCode 字符串，不感知定义实体、版本链和表结构；
 * 当前实现为自研网关 {@code SelfProcessEngineGateway}。</p>
 */
public interface ProcessEngineGateway {

    String getName();

    /** 该编码是否已有已发布且可用的定义 */
    boolean isPublished(String flowCode);

    /** 只读投影当前生效（或最新）定义的元信息，查不到返回 null */
    EngineDefinitionView view(String flowCode);

    /** 保证该编码有已发布定义：已有则跳过，未发布则发布，没有则按模板导入并发布 */
    boolean ensurePublished(String flowCode, String flowName);

    /** 发布最新版本定义（导入 JSON 后升版用；会把旧版本置为失效） */
    boolean publishLatest(String flowCode);

    boolean unpublish(String flowCode);

    boolean copy(String flowCode);

    String exportJson(String flowCode);

    /** 导出最新版本定义 JSON（含未发布草稿），供自研设计器加载编辑 */
    String latestJson(String flowCode);

    /** 导入定义 JSON（覆盖 flowCode/flowName），返回新定义 id */
    String importJson(String flowCode, String flowName, String definitionJson);

    /**
     * 最新版本定义 id（含未发布草稿），供设计器编辑。
     *
     * <p>与 {@link #view} 的区别：view 优先已发布版本，设计器必须落在最新版本上，
     * 否则导入/复制出来的草稿会被已发布版本遮蔽、画完也改不到正确的那条。</p>
     */
    Long latestDefinitionId(String flowCode);

    @Data
    class EngineDefinitionView {
        private Long definitionId;
        private String flowCode;
        private String flowName;
        private String version;
        private Integer publishStatus;
        private Integer activityStatus;
        private Integer nodeCount;
        private String category;
        private String formPath;
    }
}
