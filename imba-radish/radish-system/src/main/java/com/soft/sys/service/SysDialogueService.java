package com.soft.sys.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.soft.sys.entity.SysDialogue;
import com.soft.sys.model.request.GetDialoguesDTO;
import com.soft.sys.model.request.RenameDTO;
import com.soft.sys.model.request.SaveDialogueDTO;
import com.soft.sys.model.request.TopDialogueDTO;
import com.soft.sys.model.vo.GetDialoguesVO;
import com.soft.sys.model.vo.GetTitleVO;
import com.soft.sys.model.vo.PageVO;

/**
* @author cyq
* @description 针对表【sys_dialogue_history(智能对话表)】的数据库操作Service
* @createDate 2025-05-30 11:01:21
*/
public interface SysDialogueService extends IService<SysDialogue> {

    PageVO<GetDialoguesVO> getDialogues(GetDialoguesDTO request);

    Long saveDialogue(SaveDialogueDTO request);

    void deleteDialogue(Long id);

    void rename(RenameDTO request);

    /**
     * 置顶/取消置顶对话
     */
    void updateTop(TopDialogueDTO request);

    /**
     * 记录一条新消息：消息条数 +1，刷新最后消息时间与摘要
     */
    void recordMessage(Long dialogueId, String content);

    /**
     * 对话仍为默认标题（或空标题）时，用首条提问内容生成标题
     */
    void initTitleFromQuestion(Long dialogueId, String question);

    GetTitleVO getTitle(Long id);
}
