package com.soft.sys.service;

import com.soft.sys.model.request.EditProcessDTO;
import com.soft.sys.model.request.GetProcessesDTO;
import com.soft.sys.model.request.ImportProcessDefDTO;
import com.soft.sys.model.request.SaveProcessDTO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.model.vo.WfProcessOptionVO;
import com.soft.sys.model.vo.WfProcessVO;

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
}
