import { RegisterDTO } from '@/types/register'
import { get, post } from '@/utils/http'

/**
 * 发送注册验证码
 * @param email 邮箱
 */
export async function sendRegistCaptchaApi(email: string | null) {
    await get('/system/message/sendRegistCaptcha', { flag: false, params: { email } })
}

/**
 * 
 * @param data 
 */
export async function registerApi(data: RegisterDTO) {
    await post('/system/auth/register', data, { flag: false })
}