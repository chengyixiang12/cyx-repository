package com.soft.sys.workflow;

import com.soft.sys.entity.WfInstance;
import com.soft.sys.entity.WfTask;
import com.soft.sys.enums.WorkflowTaskActionEnum;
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
 * @Author: cyx
 * @Description: 工作流引擎接口
 * @DateTime: 2026/11/19 11:30
 **/
public interface WorkflowEngine {

    /**
     * 引擎标识，落库到 wf_instance.engine
     */
    String getName();

    /**
     * 发起流程后，推进到第一批待办任务
     *
     * @param instance     流程实例（engineData 已写入引擎私有数据）
     * @param assigneeIds  发起时指定的审批人id序列
     * @return 推进结果；finished 表示无需审批直接结束，tasks 为空
     */
    Resolution resolveFirstTasks(WfInstance instance, List<Long> assigneeIds);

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
