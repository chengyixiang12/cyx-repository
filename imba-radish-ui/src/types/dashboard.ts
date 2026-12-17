/**
 * 首页数据类型（全部为当前登录人的个人数据）
 */

export interface RecentLoginVO {
  /** 登录时间 */
  loginTime: string
  /** 登录 IP */
  ipAddress: string
  /** 操作系统/浏览器信息 */
  osBrowserInfo: string
}

export interface RecentDialogueVO {
  /** 对话 ID（后端以字符串返回，雪花 id 避免精度丢失） */
  id: string
  /** 对话标题 */
  title: string
  /** 创建时间 */
  createTime: string
}
