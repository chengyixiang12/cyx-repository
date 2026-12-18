// route.js
import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import MainLayout from '../layouts/MainLayout.vue'
import type { MenuItem } from '../types/menu'
import { getMenuRouteApi } from '@/api/menu'
import { showMessage } from '@/utils/message'
import { useTheme } from '@/composables/useTheme'

// -------------------- 1. 组件动态导入映射表 --------------------
// 所有 views 下的 vue 文件，按相对路径生成 key，避免字符串拼接路径
const viewModules = import.meta.glob('../views/**/*.vue')
const componentMap: Record<string, () => Promise<unknown>> = {}
for (const path in viewModules) {
  // 例：'../views/system/user/UserList.vue' -> 'system/user/UserList'
  const key = path
    .replace('../views/', '')
    .replace('.vue', '')
    .replace(/\/+/g, '/')
  componentMap[key] = viewModules[path]
}

// -------------------- 2. 默认元信息 --------------------
const defaultMeta = {
  requiresAuth: true,
  isClose: true,
  visible: 1
}

// -------------------- 3. 静态基础路由 --------------------
const constantRoutes: RouteRecordRaw[] = [
  {
    path: '/',
    name: 'MainLayout',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',            // 相对路径
        name: 'dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: { ...defaultMeta, title: '首页', isClose: false }
      },
      {
        path: 'profile',              // 相对路径
        name: 'Profile',
        component: () => import('../views/system/PersonalCenter.vue'),
        meta: { ...defaultMeta, title: '个人中心' }
      }
    ]
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/login/Login.vue'),
    meta: { title: '登录', requiresAuth: false, isClose: false, visible: 1 }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/register/Register.vue'),
    meta: { title: '注册', requiresAuth: false, isClose: false, visible: 1 }
  },
  {
    path: '/forgotPassword',
    name: 'forgotPassword',
    component: () => import('../views/login/ForgotPassword.vue'),
    meta: { title: '忘记密码', requiresAuth: false, isClose: false, visible: 1 }
  }
]

// -------------------- 4. 创建路由实例并立即添加全局 404 --------------------
const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: constantRoutes
})

// 全局 404 放在最后，且不作为需要动态移除的路由
router.addRoute({
  path: '/:pathMatch(.*)*',
  name: '404',
  component: () => import('../views/error/404.vue'),
  meta: { title: '404', requiresAuth: false }
})

// -------------------- 5. 动态路由状态管理 --------------------
let dynamicRoutesAdded = false
const addedRouteNames = new Set<string>()   // 记录动态添加的路由名称
let menuLoadingPromise: Promise<void> | null = null
let loadedToken: string | null = null       // 当前路由表是按哪个 token 加载的

/**
 * 确保动态路由已按当前（或指定）token 加载就绪。
 *
 * 抽成显式函数供两处共用：
 * - 守卫：导航时按需加载；
 * - 登录流程：跳转前主动 await，避免「路由仍在异步加载、导航已放行」的竞态
 *   ——该竞态表现为地址栏已是 /dashboard，但视图仍停在登录页（控制台无任何报错）。
 *
 * token 发生变化（换账号 / 重新登录）时必须重建路由表：旧路由是按上一个账号菜单注册的。
 */
export async function ensureRoutesReady(expectedToken?: string | null): Promise<void> {
  if (dynamicRoutesAdded && expectedToken && loadedToken && loadedToken !== expectedToken) {
    resetDynamicRoutes()
  }
  if (dynamicRoutesAdded) return
  if (!menuLoadingPromise) {
    const tokenForLoad = expectedToken ?? sessionStorage.getItem('Authorization')
    menuLoadingPromise = (async () => {
      try {
        const menus = await getMenuRouteApi()
        if (!menus || menus.length === 0) {
          // 空菜单不能当作加载成功：否则路由表永远是空的，点任何菜单都会落到 404
          throw new Error('当前账号未获取到任何菜单')
        }
        await addDynamicRoutes(menus)
        dynamicRoutesAdded = true
        loadedToken = tokenForLoad
      } finally {
        menuLoadingPromise = null
      }
    })()
  }
  await menuLoadingPromise
}

// -------------------- 6. 根据菜单生成路由配置 --------------------
function generateRoutes(menus: MenuItem[], parentPath = ''): RouteRecordRaw[] {
  const routes: RouteRecordRaw[] = []

  menus.forEach(menu => {
    // 有子菜单的情况
    if (menu.children?.length) {
      if (!menu.component) {
        // 纯目录，递归处理子菜单
        routes.push(...generateRoutes(menu.children, menu.path))
      } else {
        // 既有组件又有子菜单，创建父路由并嵌套子路由
        const route = createRouteFromMenu(menu, parentPath)
        route.children = generateRoutes(menu.children, menu.path)
        routes.push(route)
      }
      return
    }

    // 叶子菜单必须有 component
    if (menu.component) {
      routes.push(createRouteFromMenu(menu, parentPath))
    }
  })

  return routes
}

function createRouteFromMenu(menu: MenuItem, parentPath = ''): RouteRecordRaw {
  if (!menu.component) {
    console.error(`菜单 "${menu.name}" 缺少 component 配置`)
    return {
      path: menu.path.startsWith('/') ? menu.path.slice(1) : menu.path,
      component: () => import('../views/error/404.vue'),
      meta: { ...defaultMeta, title: menu.name }
    }
  }

  // 从映射表中获取组件导入函数
  const componentImport = componentMap[menu.component.replace(/\\/g, '/')]  // 兼容 Windows 路径
  if (!componentImport) {
    console.error(`组件映射未找到: ${menu.component}`)
    return {
      path: menu.path.startsWith('/') ? menu.path.slice(1) : menu.path,
      component: () => import('../views/error/404.vue'),
      meta: { ...defaultMeta, title: menu.name }
    }
  }

  // 确保 path 为相对片段（去除前后斜杠），这样才能正确拼接在父级路由下
  const cleanPath = menu.path.replace(/^\/|\/$/g, '')
  // 可以保留一个前导/用于显示，但实际注册路由时使用相对路径更安全
  // 这里根据业务习惯：如果是根级菜单可能期望绝对路径，但作为 MainLayout 的子路由必须相对。
  // 我们统一处理为相对路径，由 addDynamicRoutes 添加到 MainLayout 时自动拼接。
  const routePath = cleanPath

  return {
    path: routePath,
    name: menu.path.replace(/\//g, '') || menu.name,  // 保证 name 唯一
    component: componentImport,
    meta: {
      ...defaultMeta,
      title: menu.name,
      icon: menu.icon,
      parentPath,
      visible: menu.visible
    }
  }
}

// -------------------- 7. 安全添加/刷新动态路由 --------------------
export async function addDynamicRoutes(menuList: MenuItem[]) {
  // 先移除之前动态添加的所有路由（404 不在 addedRouteNames 中，不会被移除）
  const removeNames = Array.from(addedRouteNames)
  // 使用 allSettled 保证即使某个移除失败也不影响其他操作
  await Promise.allSettled(
    removeNames.map(name => {
      try {
        router.removeRoute(name)
      } catch (e) {
        console.warn(`移除路由 ${name} 失败：`, e)
      }
    })
  )
  addedRouteNames.clear()

  const dynamicRoutes = generateRoutes(menuList)

  // 逐条添加到 MainLayout 下
  for (const route of dynamicRoutes) {
    try {
      router.addRoute('MainLayout', route)
      if (route.name) {
        addedRouteNames.add(route.name as string)
      }
    } catch (e) {
      console.error(`添加路由失败: ${route.path}`, e)
    }
  }
}

// -------------------- 7.1 重置动态路由 --------------------
/**
 * 退出登录、切换账号或认证失效时调用。
 * 动态路由是按「当前账号的菜单」注册的，如果不清空，新账号会复用上一个账号的路由表：
 * 侧边栏显示新账号的菜单，但路由表里没有对应记录，点进去就是 404。
 */
export function resetDynamicRoutes() {
  const names = Array.from(addedRouteNames)
  for (const name of names) {
    try {
      router.removeRoute(name)
    } catch (e) {
      console.warn(`移除路由 ${name} 失败：`, e)
    }
  }
  addedRouteNames.clear()
  dynamicRoutesAdded = false
  menuLoadingPromise = null
  loadedToken = null
}

// -------------------- 8. 全局导航守卫 --------------------
// 采用 Vue Router 4 的「返回值」风格守卫：不要声明 next 参数。
// 一旦声明了 next（函数长度 > 2），async 守卫 resolve 时若未手动调用 next()，
// vue-router 会抛 "The next callback was never called" + "Invalid navigation guard"，
// 导致导航失败、页面白屏（刷新动态路由页面时必现）。return location / true 由框架统一接管。
router.beforeEach(async (to) => {
  // 统一的 token 获取函数（可替换为 store）
  const getToken = () => sessionStorage.getItem('Authorization')
  const token = getToken()

  // 白名单路径直接放行
  const whiteList = ['/login', '/register', '/forgotPassword', '/404']
  if (whiteList.includes(to.path)) {
    // 已登录访问登录页 → 回首页；但动态路由尚未加载时不能让守卫空转，
    // 否则「菜单加载失败 → /login → /」会互相弹跳，表现为页面反复刷新、token 被清空。
    if (to.path === '/login' && token && dynamicRoutesAdded) {
      return '/'
    }
    return true
  }

  // 非白名单需认证
  if (to.meta.requiresAuth !== false && !token) {
    return { path: '/login', query: { redirect: encodeURIComponent(to.fullPath), error: 'unauthorized' } }
  }

  // 已登录且未加载动态路由 → 开始加载
  if (token && !dynamicRoutesAdded) {
    let loadError: unknown = null
    try {
      // 复用统一入口：与登录流程共享同一份加载 Promise，避免并发/换账号时状态错乱
      await ensureRoutesReady(token)
    } catch (err) {
      loadError = err
    }

    if (loadError) {
      console.error('菜单加载失败：', loadError)
      // 认证失效（401/10003/10005/10006）已由请求拦截器 clearCache 并跳转登录页，
      // 这里只处理「有 token 但拿不到菜单」的情况，避免和拦截器重复跳转导致循环。
      if (!getToken()) {
        return { path: '/login', query: { error: 'unauthorized' }, replace: true }
      }
      showMessage('菜单加载失败，请重新登录', 'error')
      resetDynamicRoutes()
      sessionStorage.removeItem('Authorization')
      return { path: '/login', query: { error: 'route_load_failed' }, replace: true }
    }

    // 菜单加载完成，放行导航：
    // - 若 to 被预解析成 404 兜底（刷新动态菜单路由时必然如此），必须按 path 重新导航一次，
    //   让 vue-router 用「刚注册好的动态路由」重新解析目标；不能展开 to（带 name 会按 name 命中 404）。
    // - 若 to 本身能正常匹配（如 '/dashboard' 静态路由），直接 true 放行即可，
    //   对静态路由再做一次重定向到相同 path，正是"URL 已变但组件未切换"的来源。
    if (to.name === '404') {
      return { path: to.path, query: to.query, hash: to.hash, replace: true }
    }
    return true
  }

  // 命中兜底 404：说明该路径没有被任何菜单路由覆盖
  if (to.name === '404' && to.path !== '/404') {
    console.warn(`路由匹配失败，跳转 404：${to.path}`)
    showMessage('未找到该页面', 'warning')
    // 用具体路径跳转，避免按 name 解析通配路由时丢失 path 参数
    return { path: '/404', replace: true }
  }

  // 其他情况放行
  return true
})

// -------------------- 9. 登录/注册/忘记密码等页面固定亮色 --------------------
// 用户偏好保留在 useTheme 中，认证页只做视觉降级，离开后自动恢复暗色。
router.afterEach((to) => {
  useTheme().syncRouteTheme(to.path)
})

export default router