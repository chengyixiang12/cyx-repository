package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.BaseConstant;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysDialogue;
import com.soft.sys.entity.SysDialogueDetails;
import com.soft.sys.mapper.SysDialogueDetailsMapper;
import com.soft.sys.mapper.SysDialogueMapper;
import com.soft.sys.model.request.GetDialoguesDTO;
import com.soft.sys.model.request.RenameDTO;
import com.soft.sys.model.request.SaveDialogueDTO;
import com.soft.sys.model.request.TopDialogueDTO;
import com.soft.sys.model.vo.GetDialoguesVO;
import com.soft.sys.model.vo.GetTitleVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.service.SysDialogueService;
import com.soft.security.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
* @author cyq
* @description 针对表【sys_dialogue_history(智能对话表)】的数据库操作Service实现
* @createDate 2025-05-30 11:01:21
*/
@Service
@RequiredArgsConstructor
public class SysDialogueServiceImpl extends ServiceImpl<SysDialogueMapper, SysDialogue>
    implements SysDialogueService {

    private final SysDialogueMapper sysDialogueMapper;

    private final SysDialogueDetailsMapper sysDialogueDetailsMapper;

    @Override
    public PageVO<GetDialoguesVO> getDialogues(GetDialoguesDTO request) {
        IPage<GetDialoguesVO> page = new Page<>(request.getPageNum(), request.getPageSize());
        // 个人助手场景：每人只能看到自己的对话，不再对管理员放开全员会话
        Long userId = SecurityUtil.getUserInfo().getId();
        page = sysDialogueMapper.getDialogues(page, request, userId);
        PageVO<GetDialoguesVO> pageVo = new PageVO<>();
        pageVo.setRecords(page.getRecords());
        pageVo.setTotal(page.getTotal());
        return pageVo;
    }

    @Override
    public Long saveDialogue(SaveDialogueDTO request) {
        SysDialogue sysDialogue = new SysDialogue();
        BeanUtils.copyProperties(request, sysDialogue);
        sysDialogueMapper.insert(sysDialogue);
        return sysDialogue.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDialogue(Long id) {
        sysDialogueMapper.deleteById(id);

        // 级联删除对话明细
        sysDialogueDetailsMapper.delete(
                Wrappers.lambdaQuery(SysDialogueDetails.class).eq(SysDialogueDetails::getParentId, id));
    }

    @Override
    public void rename(RenameDTO request) {
        SysDialogue sysDialogue = new SysDialogue();
        sysDialogue.setId(request.getId());
        sysDialogue.setTitle(request.getTitle());
        sysDialogueMapper.updateById(sysDialogue);
    }

    @Override
    public void updateTop(TopDialogueDTO request) {
        Long userId = SecurityUtil.getUserInfo().getId();
        SysDialogue dialogue = sysDialogueMapper.selectById(request.getId());
        if (dialogue == null || !userId.equals(dialogue.getCreateBy())) {
            throw new GlobalException("对话不存在或无权操作");
        }
        sysDialogueMapper.update(null, Wrappers.lambdaUpdate(SysDialogue.class)
            .eq(SysDialogue::getId, request.getId())
            .set(SysDialogue::getTopFlag, request.getTopFlag()));
    }

    @Override
    public void recordMessage(Long dialogueId, String content) {
        if (dialogueId == null) {
            return;
        }
        sysDialogueMapper.recordMessage(dialogueId, buildMessagePreview(content), LocalDateTime.now());
    }

    /**
     * 把消息内容清洗成单行纯文本摘要：去掉代码块、图片、链接语法和 Markdown 标记，并截断长度
     */
    private static String buildMessagePreview(String content) {
        if (content == null || content.isBlank()) {
            return null;
        }
        String text = content
            .replaceAll("(?s)```.*?```", " [代码块] ")
            .replaceAll("!\\[[^\\]]*\\]\\([^)]*\\)", " [图片] ")
            .replaceAll("\\[([^\\]]*)\\]\\([^)]*\\)", "$1")
            .replaceAll("[#>*`~|]+", " ")
            .replaceAll("\\s+", " ")
            .trim();
        if (text.isEmpty()) {
            return null;
        }
        int maxLength = BaseConstant.DIALOGUE_PREVIEW_MAX_LENGTH;
        return text.length() > maxLength ? text.substring(0, maxLength) : text;
    }

    @Override
    public void initTitleFromQuestion(Long dialogueId, String question) {
        if (dialogueId == null || question == null || question.isBlank()) {
            return;
        }
        SysDialogue dialogue = sysDialogueMapper.selectById(dialogueId);
        if (dialogue == null) {
            return;
        }
        String currentTitle = dialogue.getTitle();
        boolean usingDefaultTitle = currentTitle == null || currentTitle.isBlank()
            || BaseConstant.DIALOGUE_DEFAULT_TITLE.equals(currentTitle.trim());
        if (!usingDefaultTitle) {
            return;
        }
        String normalized = question.replaceAll("\\s+", " ").trim();
        if (normalized.isEmpty()) {
            return;
        }
        int maxLength = BaseConstant.DIALOGUE_TITLE_MAX_LENGTH;
        String autoTitle = normalized.length() > maxLength
            ? normalized.substring(0, maxLength)
            : normalized;
        // 仅当标题仍为默认值时才写入，避免覆盖用户并发重命名的结果
        sysDialogueMapper.update(null, Wrappers.lambdaUpdate(SysDialogue.class)
            .eq(SysDialogue::getId, dialogueId)
            .and(wrapper -> wrapper
                .isNull(SysDialogue::getTitle)
                .or()
                .eq(SysDialogue::getTitle, "")
                .or()
                .eq(SysDialogue::getTitle, BaseConstant.DIALOGUE_DEFAULT_TITLE))
            .set(SysDialogue::getTitle, autoTitle));
    }

    @Override
    public GetTitleVO getTitle(Long id) {
        GetTitleVO getTitleVo = new GetTitleVO();
        SysDialogue sysDialogue = sysDialogueMapper.selectById(id);
        getTitleVo.setId(String.valueOf(id));
        getTitleVo.setTitle(sysDialogue.getTitle());
        return getTitleVo;
    }

}




