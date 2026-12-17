import { ref } from 'vue'

export type ThemeMode = 'light' | 'dark'

const STORAGE_KEY = 'radish-theme'

/**
 * 强制亮色的路由前缀（登录、注册、忘记密码等未登录页面）。
 * 这些页面不跟随主题切换，始终使用亮色令牌，避免品牌视觉被暗色破坏。
 */
const LIGHT_ONLY_PATHS = ['/login', '/register', '/forgotPassword']

/** 判断某个路径是否属于「只允许亮色」的页面 */
export const isLightOnlyPath = (path: string): boolean =>
  LIGHT_ONLY_PATHS.some((prefix) => path === prefix || path.startsWith(`${prefix}/`))

/** 取当前浏览器路径，并去掉部署 base 前缀（支持子路径部署） */
const currentPath = (): string => {
  const base = import.meta.env.BASE_URL || '/'
  const path = window.location.pathname
  if (base !== '/' && path.startsWith(base)) {
    return `/${path.slice(base.length)}`
  }
  return path
}

/**
 * 模块级单例：顶栏开关与各页面通过 useTheme 共享同一份状态。
 */
const theme = ref<ThemeMode>('light')

const isThemeMode = (value: string | null): value is ThemeMode =>
  value === 'light' || value === 'dark'

/** 真正落地到 DOM：dark 为 true 才挂 .dark 类 */
const paint = (dark: boolean) => {
  const root = document.documentElement
  root.classList.toggle('dark', dark)
  root.dataset.theme = dark ? 'dark' : 'light'
  root.style.colorScheme = dark ? 'dark' : 'light'
}

/**
 * 切换主题瞬间抑制全站过渡，避免所有颜色同时渐变产生拖影。
 * 做法：临时挂 theme-switching 类关闭 transition → 改 DOM → 强制回流 →
 * 下一帧再恢复，这样新配色直接到位，不会过渡。
 */
const paintWithSuppressedTransitions = (dark: boolean) => {
  const root = document.documentElement
  if (root.classList.contains('dark') === dark) return
  root.classList.add('theme-switching')
  paint(dark)
  void root.offsetWidth
  requestAnimationFrame(() => {
    requestAnimationFrame(() => root.classList.remove('theme-switching'))
  })
}

export function useTheme() {
  /** 应用启动时调用：优先用户选择，其次跟随系统偏好。 */
  const initTheme = () => {
    let saved: string | null
    try {
      saved = localStorage.getItem(STORAGE_KEY)
    } catch {
      saved = null
    }

    const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches
    const mode: ThemeMode = isThemeMode(saved) ? saved : prefersDark ? 'dark' : 'light'
    theme.value = mode
    // 首屏若直接落在认证页，先按亮色绘制，避免暗色闪一下再被纠正
    paint(mode === 'dark' && !isLightOnlyPath(currentPath()))
  }

  const setTheme = (mode: ThemeMode) => {
    theme.value = mode
    paintWithSuppressedTransitions(mode === 'dark' && !isLightOnlyPath(currentPath()))
    try {
      localStorage.setItem(STORAGE_KEY, mode)
    } catch {
      // 隐私模式下 localStorage 可能不可用，内存状态仍然生效
    }
  }

  const toggleTheme = () => {
    setTheme(theme.value === 'dark' ? 'light' : 'dark')
  }

  /**
   * 路由切换后同步主题：
   * 用户偏好保留在 theme 中，认证页临时降级为亮色，离开后自动恢复。
   */
  const syncRouteTheme = (path: string) => {
    paintWithSuppressedTransitions(theme.value === 'dark' && !isLightOnlyPath(path))
  }

  return { theme, initTheme, setTheme, toggleTheme, syncRouteTheme }
}
