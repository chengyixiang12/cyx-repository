/**
 * 系统品牌运行时配置。
 *
 * 数据来源优先级：后端公开接口 /systemConfig/public（系统设置页保存的值） > localStorage 上次成功缓存 > .env / 内置默认值。
 * 修改系统名称等品牌信息无需重新构建前端：在「系统设置」页保存后刷新即可生效。
 * 相关常量统一维护在 ./systemConfig。
 */
import { reactive } from 'vue';
import { getPublicSystemConfigApi } from '@/api/systemConfig';
import {
  APP_CONFIG_STORAGE_KEY,
  DEFAULT_APP_NAME,
  DEFAULT_LOGO_TEXT,
  NAME_PLACEHOLDER,
  SYSTEM_CONFIG_KEYS,
  createDefaultConfigValues
} from './systemConfig';

export interface AppConfig {
  /** 系统名称 */
  name: string;
  /** 品牌标识字：取配置的 logo 标识字，留空时取系统名称首字 */
  logoText: string;
  /** 品牌标语 */
  slogan: string;
  /** 页脚版权文案（已解析 {name} 占位符） */
  footerText: string;
  /** 登录页欢迎语（已解析 {name} 占位符） */
  welcomeText: string;
}

const envName = (import.meta.env.VITE_APP_NAME || '').trim() || DEFAULT_APP_NAME;

/** 与后端 SystemConfigConstant.DEFAULT_BRAND_CONFIGS 默认值保持一致 */
const DEFAULT_VALUES: Record<string, string> = createDefaultConfigValues(envName);

/**
 * 解析文案中的 {name} 占位符：改名后页脚/欢迎语中的系统名称自动跟随
 */
export function resolveTemplate(template: string, name: string): string {
  return (template || '').split(NAME_PLACEHOLDER).join(name);
}

export const appConfig = reactive<AppConfig>({
  name: envName,
  logoText: Array.from(envName)[0] || DEFAULT_LOGO_TEXT,
  slogan: DEFAULT_VALUES[SYSTEM_CONFIG_KEYS.APP_SLOGAN],
  footerText: resolveTemplate(DEFAULT_VALUES[SYSTEM_CONFIG_KEYS.APP_FOOTER_TEXT], envName),
  welcomeText: resolveTemplate(DEFAULT_VALUES[SYSTEM_CONFIG_KEYS.APP_WELCOME_TEXT], envName)
});

/**
 * 应用原始配置键值：解析占位符并同步响应式对象、浏览器标题与本地缓存
 */
export function applyAppConfig(rawValues?: Record<string, string> | null, persist = true): void {
  const values: Record<string, string> = { ...DEFAULT_VALUES };
  if (rawValues) {
    for (const key of Object.keys(DEFAULT_VALUES)) {
      if (typeof rawValues[key] === 'string') {
        values[key] = rawValues[key];
      }
    }
  }

  const name = (values[SYSTEM_CONFIG_KEYS.APP_NAME] || '').trim() || envName;
  const logoRaw = (values[SYSTEM_CONFIG_KEYS.APP_LOGO_TEXT] || '').trim();
  appConfig.name = name;
  appConfig.logoText = logoRaw || Array.from(name)[0] || DEFAULT_LOGO_TEXT;
  appConfig.slogan = (values[SYSTEM_CONFIG_KEYS.APP_SLOGAN] || '').trim();
  appConfig.footerText = resolveTemplate((values[SYSTEM_CONFIG_KEYS.APP_FOOTER_TEXT] || '').trim(), name);
  appConfig.welcomeText = resolveTemplate((values[SYSTEM_CONFIG_KEYS.APP_WELCOME_TEXT] || '').trim(), name);

  if (typeof document !== 'undefined') {
    document.title = name;
  }

  if (persist) {
    try {
      localStorage.setItem(APP_CONFIG_STORAGE_KEY, JSON.stringify(values));
    } catch {
      // 存储不可用时忽略，不影响页面展示
    }
  }
}

/**
 * 启动时先用上次成功拉取的配置同步渲染，减少等待接口造成的品牌闪烁
 */
export function initAppConfigFromCache(): void {
  try {
    const cached = localStorage.getItem(APP_CONFIG_STORAGE_KEY);
    if (cached) {
      applyAppConfig(JSON.parse(cached) as Record<string, string>, false);
    }
  } catch {
    // 缓存损坏则忽略，使用默认值
  }
}

/**
 * 从后端拉取公开配置并应用；超时或失败时保持缓存/默认值，不阻塞页面
 */
export async function loadAppConfig(timeout = 1500): Promise<void> {
  try {
    const data = await getPublicSystemConfigApi(timeout);
    if (data && typeof data === 'object') {
      applyAppConfig(data);
    }
  } catch {
    // 后端不可用时静默回退
  }
}
