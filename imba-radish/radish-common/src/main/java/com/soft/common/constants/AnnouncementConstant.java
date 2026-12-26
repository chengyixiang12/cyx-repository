package com.soft.common.constants;

/**
 * 公告模块常量
 *
 * @author cyx
 */
public final class AnnouncementConstant {

    private AnnouncementConstant() {
    }

    /**
     * 公告状态：已发布（登录页可见）
     */
    public static final Integer STATUS_PUBLISHED = 1;

    /**
     * 公告状态：草稿
     */
    public static final Integer STATUS_DRAFT = 0;

    /**
     * 登录页公告最多展示条数
     */
    public static final int LOGIN_ANNOUNCEMENT_LIMIT = 5;

    /**
     * 权限码：查看公告
     */
    public static final String PERM_VIEW = "sys_announcement_view";

    /**
     * 权限码：新增公告
     */
    public static final String PERM_ADD = "sys_announcement_add";

    /**
     * 权限码：编辑/发布公告
     */
    public static final String PERM_EDIT = "sys_announcement_edit";

    /**
     * 权限码：删除公告
     */
    public static final String PERM_DEL = "sys_announcement_del";
}
