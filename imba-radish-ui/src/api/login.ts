import { LoginDTO, LoginVO, SliderCaptchaVO, LoginAnnouncementVO } from '../types/login';
import { post, get } from '@/utils/http';

/**
 * 获取登录页公告（仅已发布，按公布时间倒序最多 5 条）
 */
export async function getLoginAnnouncementsApi(): Promise<LoginAnnouncementVO[]> {
  const res = await get<LoginAnnouncementVO[]>('/system/auth/loginAnnouncements', { flag: false, silent: true });
  return res.data || [];
}

/**
 * 获取滑块验证码
 */
export async function getSliderCaptcha(uuid: string): Promise<SliderCaptchaVO> {
  const res = await get<SliderCaptchaVO>('/system/auth/getSliderCaptcha', { flag: false, params: { uuid }, silent: true });
  return res.data;
}

/**
 * 校验滑块验证码（失败时由组件自行提示，不弹全局 toast）
 */
export async function verifySliderCaptcha(uuid: string, x: number): Promise<void> {
  await post('/system/auth/verifySliderCaptcha', { uuid, x }, { flag: false, silent: true });
}

/**
 * 用户登录
 * @param data 登录参数
 * @param passEncode 加密密码
 */
export async function login(data: LoginDTO): Promise<LoginVO> {
  const res = await post<LoginVO>('/system/auth/login', data, { flag: false });
  return res.data;
}

/**
* 退出登录
*/
export async function logouted(): Promise<any> {
  const res = await get('/system/logout', { flag: true });
  return res.data
}

/**
 * 发送登录验证码
 * @param email 
 */
export async function sendCaptchaApi(email: string): Promise<string> {
  const res = await get('/system/message/sendLoginCaptcha', { flag: false, params: { email } })
  return res.msg
}
/**
 * 发送忘记密码验证码
 * @param email
 */
export async function sendForgotPasswordCaptchaApi(email: string): Promise<string> {
  const res = await get('/system/message/sendForgotPasswordCaptcha', { flag: false, params: { email } })
  return res.msg
}

/**
 * 忘记密码-通过邮箱验证码重置密码
 * @param email 邮箱
 * @param verificationCode 邮箱验证码
 * @param password RSA 加密后的新密码
 */
export async function forgotPasswordApi(email: string, verificationCode: string, password: string): Promise<string> {
  const res = await post('/system/auth/forgotPassword', { email, verificationCode, password }, { flag: false, silent: true })
  return res.msg
}
