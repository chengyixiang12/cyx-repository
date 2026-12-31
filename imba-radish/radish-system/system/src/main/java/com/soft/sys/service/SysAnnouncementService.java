package com.soft.sys.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.soft.sys.entity.SysAnnouncement;
import com.soft.sys.model.request.EditAnnouncementDTO;
import com.soft.sys.model.request.EditAnnouncementStatusDTO;
import com.soft.sys.model.request.PageAnnouncementDTO;
import com.soft.sys.model.request.SaveAnnouncementDTO;
import com.soft.sys.model.vo.AnnouncementVO;
import com.soft.sys.model.vo.LoginAnnouncementVO;
import com.soft.sys.model.vo.PageVO;

import java.util.List;

/**
 * 公告服务
 *
 * @author cyq
 */
public interface SysAnnouncementService extends IService<SysAnnouncement> {

    PageVO<AnnouncementVO> pageAnnouncements(PageAnnouncementDTO request);

    AnnouncementVO getAnnouncement(Long id);

    void saveAnnouncement(SaveAnnouncementDTO request);

    void editAnnouncement(EditAnnouncementDTO request);

    void deleteAnnouncement(Long id);

    void updateStatus(EditAnnouncementStatusDTO request);

    /**
     * 登录页公告：仅已发布，按公布时间倒序取最新若干条
     */
    List<LoginAnnouncementVO> getLoginAnnouncements();
}
