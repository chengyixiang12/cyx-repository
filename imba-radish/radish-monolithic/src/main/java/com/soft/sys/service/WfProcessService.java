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
}
