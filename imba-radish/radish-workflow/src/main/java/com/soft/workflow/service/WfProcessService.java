package com.soft.workflow.service;

import com.soft.workflow.model.request.EditProcessDTO;
import com.soft.workflow.model.request.GetProcessesDTO;
import com.soft.workflow.model.request.ImportProcessDefDTO;
import com.soft.workflow.model.request.SaveProcessDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.workflow.model.vo.WfListenerOptionVO;
import com.soft.workflow.model.vo.WfProcessOptionVO;
import com.soft.workflow.model.vo.WfProcessVO;
import com.soft.workflow.model.vo.WfUserOptionVO;

import java.util.List;

/** 流程目录（业务侧流程元数据）服务。 */
public interface WfProcessService {

    PageVO<WfProcessVO> getProcesses(GetProcessesDTO request);

    WfProcessVO getProcess(Long id);

    /** 发起流程下拉：只返回可发起的流程 */
    List<WfProcessOptionVO> getOptions();

    void saveProcess(SaveProcessDTO request);

    void editProcess(EditProcessDTO request);

    void deleteProcess(Long id);

    void toggleStatus(Long id, Integer status);

    void publish(String processKey);

    void unpublish(String processKey);

    void copyDefinition(String processKey);

    String exportDefinition(String processKey);

    void importDefinition(ImportProcessDefDTO request);

    /**
     * 设计器可编辑的定义 id（最新版本，含未发布草稿）；流程尚无定义时自动按模板补齐。
     *
     * <p>返回 String 而非 Long：定义 id 是 19 位雪花，超出 JS 安全整数范围，
     * 直接以 number 下发会被前端四舍五入成另一个 id。</p>
     */
    String getDesignDefinitionId(String processKey);

    /**
     * 读取设计器可编辑的流程定义 JSON（最新版本，含未发布草稿）。
     * 流程尚无定义时按默认模板补齐后返回。
     */
    String getDesignerDsl(String processKey);

    /**
     * 设计器可选的监听器 Bean（实现 FlowListener 的那些），供节点/连线属性面板下拉
     */
    List<WfListenerOptionVO> getListenerOptions();

    /**
     * 指定角色下启用的用户下拉：节点先选角色再选办理人时用于收窄候选。
     *
     * @param roleCode 角色编码；为空返回空列表
     */
    List<WfUserOptionVO> getRoleUserOptions(String roleCode);
}
