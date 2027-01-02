package com.soft.workflow.engine;

import com.soft.workflow.entity.WfInstance;
import com.soft.workflow.entity.WfTask;
import com.soft.workflow.enums.WorkflowTaskActionEnum;
import lombok.Data;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 工作流执行引擎抽象。
 *
 * <p>门面层（WorkflowService）只依赖本接口完成流程推进，业务层与页面不感知具体引擎。
 * 当前唯一实现为项目自研引擎 {@code SelfWorkflowEngine}。</p>
 *
 * @auther cyx
 *  工作流引擎接口
 * @date 2026/11/19 11:30
 **/
public interface WorkflowEngine {

    /**
     * 引擎标识，落库到 wf_instance.engine
     */
    String getName();

    /**
     * 发起流程后，推进到第一批待办任务。
     * 办理人由各节点 config.assignee 表达式解析，发起方不再指定审批人。
     *
     * @param instance 流程实例
     * @return 推进结果；finished 表示无需审批直接结束，tasks 为空
     */
    Resolution resolveFirstTasks(WfInstance instance);

    /**
     * 任务办理完成后，推进到下一批待办任务
     *
     * <p>三种动作语义不同：</p>
     * <ul>
     *   <li>通过：沿当前节点出边继续，遇并行网关按分支派发；</li>
     *   <li>驳回：回退到 {@code targetNodeKey}（为空则退回上一个已办任务节点），
     *       并作废并行分支的到达记录；无可回退节点时返回 finished（流程终止）；</li>
     *   <li>转办：只换办理人，不推进节点，返回空任务且未结束。</li>
     * </ul>
     *
     * @param instance      流程实例
     * @param handledTask   刚办理完的任务
     * @param action        办理动作（通过/驳回/转办）
     * @param targetNodeKey 驳回目标节点 id；仅驳回时有效，可为空
     * @return 推进结果
     */
    Resolution resolveNextTasks(WfInstance instance, WfTask handledTask, WorkflowTaskActionEnum action,
                                String targetNodeKey);

    /**
     * 查询任务所在节点的多人办理模式（会签/或签）及会签通过比例。
     *
     * <p>门面层在办理通过时需要知道该节点是否要等其他人一起通过：
     * 会签节点必须等同一节点下已通过人数达到比例才推进；或签节点任一人通过即推进
     * 并作废其余待办。普通审批节点（单人）返回 null。</p>
     *
     * @param instance 流程实例
     * @param taskKey  任务节点标识（即节点 id）
     * @return 多人办理配置；非多人办理节点返回 null
     */
    MultiApproveConfig getMultiApproveConfig(WfInstance instance, String taskKey);

    /**
     * 多人办理节点配置：会签 / 或签 + 会签通过比例（1-100，默认 100 即全员通过）
     */
    @Data
    class MultiApproveConfig {
        /** 会签：按 approveRatio 比例通过才推进 */
        private boolean countersign;
        /** 或签：任一人通过即推进 */
        private boolean orSign;
        /** 会签通过比例，仅 countersign 生效 */
        private int approveRatio = 100;
    }

    /**
     * 引擎产出的下一个待办任务描述
     */
    @Data
    class NextTask {

        /**
         * 节点序号；从1开始
         */
        private Integer nodeOrder;

        /**
         * 任务节点标识
         */
        private String taskKey;

        /**
         * 任务节点名称
         */
        private String taskName;

        /**
         * 办理人id；为空表示引擎无法从节点配置解析，由门面层按历史办理人/发起人兜底
         */
        private Long assigneeId;
    }

    /**
     * 引擎推进结果。
     *
     * <p>必须把「流程结束」「并行分支等待汇聚」「继续有待办」三种情况区分开：
     * 早期实现用空任务列表表示结束，会把并行分支的挂起误判成流程完成。</p>
     */
    @Data
    class Resolution {

        /** 流程是否已走到结束节点（或驳回到无路可退） */
        private boolean finished;

        /** 是否在并行汇聚点等待其它分支（实例仍运行中，但当前无待办产生） */
        private boolean waiting;

        /** 本批派发的待办任务 */
        private List<NextTask> tasks = Collections.emptyList();

        public static Resolution finished() {
            Resolution resolution = new Resolution();
            resolution.setFinished(true);
            return resolution;
        }

        public static Resolution waiting() {
            Resolution resolution = new Resolution();
            resolution.setWaiting(true);
            return resolution;
        }

        public static Resolution of(List<NextTask> tasks) {
            Resolution resolution = new Resolution();
            resolution.setTasks(tasks == null ? Collections.emptyList() : new ArrayList<>(tasks));
            return resolution;
        }
    }
}
