/**
 * "记住用户名"本地存储工具
 *
 * 安全约定：只保存用户名，绝不保存密码。
 * 密码属于敏感凭据，任何前端可逆存储都可被 XSS 读取，因此不提供密码存储能力。
 */

const REMEMBERED_USERNAME_KEY = 'remembered_username';

/** 读取已记住的用户名，未记住时返回空串 */
export function getRememberedUsername(): string {
  try {
    return localStorage.getItem(REMEMBERED_USERNAME_KEY) || '';
  } catch {
    // 隐私模式等场景下 localStorage 可能不可用
    return '';
  }
}

/** 记住用户名 */
export function setRememberedUsername(username: string): void {
  try {
    localStorage.setItem(REMEMBERED_USERNAME_KEY, username);
  } catch {
    // 存储不可用时静默降级，不影响登录主流程
  }
}

/** 清除已记住的用户名（用户取消勾选时调用） */
export function clearRememberedUsername(): void {
  try {
    localStorage.removeItem(REMEMBERED_USERNAME_KEY);
  } catch {
    // 同上，静默降级
  }
}
