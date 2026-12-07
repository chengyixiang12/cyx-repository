package com.soft.sys.workflow;

import lombok.Data;

/**
 * 流程定义管理页与底层引擎之间的窄接口。
 *
 * <p>门面只认 flowCode 字符串，不感知 warm-flow 实体、版本链和表结构；
 * noop / warm 各有一个实现，靠 {@code radish.workflow.engine} 互斥注册。</p>
 */
public interface ProcessEngineGateway {

    String getName();

    /** false 表示当前是内置线性引擎，页面隐藏发布相关操作、发起下拉不过滤引擎状态 */
    boolean isAvailable();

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

    /** 导入定义 JSON（覆盖 flowCode/flowName），返回新定义 id */
    String importJson(String flowCode, String flowName, String definitionJson);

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
