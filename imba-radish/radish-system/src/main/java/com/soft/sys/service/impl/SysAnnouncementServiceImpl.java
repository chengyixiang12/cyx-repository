package com.soft.sys.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.soft.common.constants.AnnouncementConstant;
import com.soft.common.exception.GlobalException;
import com.soft.sys.entity.SysAnnouncement;
import com.soft.sys.mapper.SysAnnouncementMapper;
import com.soft.sys.model.request.EditAnnouncementDTO;
import com.soft.sys.model.request.EditAnnouncementStatusDTO;
import com.soft.sys.model.request.PageAnnouncementDTO;
import com.soft.sys.model.request.SaveAnnouncementDTO;
import com.soft.sys.model.vo.AnnouncementVO;
import com.soft.sys.model.vo.LoginAnnouncementVO;
import com.soft.sys.model.vo.PageVO;
import com.soft.sys.service.SysAnnouncementService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 公告服务实现
 *
 * @author cyq
 */
@Service
@RequiredArgsConstructor
public class SysAnnouncementServiceImpl extends ServiceImpl<SysAnnouncementMapper, SysAnnouncement>
    implements SysAnnouncementService {

    @Override
    public PageVO<AnnouncementVO> pageAnnouncements(PageAnnouncementDTO request) {
        String keyword = request.getKeyword();
        boolean hasKeyword = keyword != null && !keyword.isBlank();
        IPage<SysAnnouncement> page = new Page<>(request.getPageNum(), request.getPageSize());
        page = baseMapper.selectPage(page, Wrappers.lambdaQuery(SysAnnouncement.class)
            .eq(request.getStatus() != null, SysAnnouncement::getStatus, request.getStatus())
            .ge(request.getPublishStartTime() != null, SysAnnouncement::getPublishTime, request.getPublishStartTime())
            .le(request.getPublishEndTime() != null, SysAnnouncement::getPublishTime, request.getPublishEndTime())
            .and(hasKeyword, wrapper -> wrapper
                .like(SysAnnouncement::getTitle, keyword)
                .or()
                .like(SysAnnouncement::getContext, keyword))
            .orderByDesc(SysAnnouncement::getPublishTime)
            .orderByAsc(SysAnnouncement::getSortOrder));
        return new PageVO<>(page.getRecords().stream().map(this::toVO).toList(), page.getTotal());
    }

    @Override
    public AnnouncementVO getAnnouncement(Long id) {
        return toVO(getExisting(id));
    }

    @Override
    public void saveAnnouncement(SaveAnnouncementDTO request) {
        SysAnnouncement entity = new SysAnnouncement();
        BeanUtils.copyProperties(request, entity);
        baseMapper.insert(entity);
    }

    @Override
    public void editAnnouncement(EditAnnouncementDTO request) {
        getExisting(request.getId());
        SysAnnouncement entity = new SysAnnouncement();
        BeanUtils.copyProperties(request, entity);
        baseMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAnnouncement(Long id) {
        getExisting(id);
        baseMapper.deleteById(id);
    }

    @Override
    public void updateStatus(EditAnnouncementStatusDTO request) {
        getExisting(request.getId());
        baseMapper.update(null, Wrappers.lambdaUpdate(SysAnnouncement.class)
            .set(SysAnnouncement::getStatus, request.getStatus())
            .eq(SysAnnouncement::getId, request.getId()));
    }

    @Override
    public List<LoginAnnouncementVO> getLoginAnnouncements() {
        return baseMapper.selectList(Wrappers.lambdaQuery(SysAnnouncement.class)
            .eq(SysAnnouncement::getStatus, AnnouncementConstant.STATUS_PUBLISHED)
            .orderByDesc(SysAnnouncement::getPublishTime)
            .last("limit " + AnnouncementConstant.LOGIN_ANNOUNCEMENT_LIMIT))
            .stream()
            .map(item -> {
                LoginAnnouncementVO vo = new LoginAnnouncementVO();
                vo.setTitle(item.getTitle());
                vo.setContext(item.getContext());
                vo.setPublishTime(item.getPublishTime());
                return vo;
            })
            .toList();
    }

    private SysAnnouncement getExisting(Long id) {
        SysAnnouncement entity = baseMapper.selectById(id);
        if (entity == null) {
            throw new GlobalException("公告不存在");
        }
        return entity;
    }

    private AnnouncementVO toVO(SysAnnouncement entity) {
        AnnouncementVO vo = new AnnouncementVO();
        BeanUtils.copyProperties(entity, vo);
        vo.setId(String.valueOf(entity.getId()));
        return vo;
    }
}
