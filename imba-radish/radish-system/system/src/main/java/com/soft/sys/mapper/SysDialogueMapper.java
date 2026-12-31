package com.soft.sys.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.soft.sys.entity.SysDialogue;
import com.soft.sys.model.request.GetDialoguesDTO;
import com.soft.sys.model.vo.GetDialoguesVO;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

/**
* @author cyq
* @description 针对表【sys_dialogue(智能对话表)】的数据库操作Mapper
* @createDate 2025-05-30 11:01:21
* @Entity com.soft.base.entity.SysDialogueHistory
*/
public interface SysDialogueMapper extends BaseMapper<SysDialogue> {

    IPage<GetDialoguesVO> getDialogues(@Param("page") IPage<GetDialoguesVO> page,
                                       @Param("request") GetDialoguesDTO request,
                                       @Param("userId") Long userId);

    /**
     * 记录一条新消息：消息条数 +1，并刷新最后消息时间与摘要
     */
    int recordMessage(@Param("dialogueId") Long dialogueId,
                      @Param("preview") String preview,
                      @Param("messageTime") LocalDateTime messageTime);
}
