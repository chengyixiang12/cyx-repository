<template>
    <el-container class="page-container">
        <!-- 顶部导航栏 -->
        <el-header class="page-header">
            <div class="header-left">
                <el-icon v-if="showLeftMenu" class="collapse-icon" @click="toggleCollapse">
                    <Expand v-if="isCollapsed" />
                    <Fold v-else />
                </el-icon>
                <span class="system-name">{{ appConfig.name }}</span>
                <img src="../assets/dashboard.png" class="logo" alt="Logo">
            </div>
            <top-module-menu v-if="moduleMenus.length" :menus="moduleMenus" :active-menu-id="activeModuleId"
                @select="handleModuleSelect" />
            <div class="header-right">
                <div class="message-icon-wrapper">
                    <el-icon class="message-icon" @click="handleMessageClick">
                        <Bell />
                        <span v-if="unreadCount > 0" class="message-dot"></span>
                    </el-icon>
                </div>
                <el-tooltip :content="uploadTooltip" placement="bottom" effect="light">
                    <div class="upload-entry" @click="togglePanel">
                        <el-icon class="upload-icon">
                            <Upload />
                            <span v-if="activeTaskCount > 0" class="upload-dot"></span>
                        </el-icon>
                    </div>
                </el-tooltip>
                <el-tooltip content="首页" placement="bottom" effect="light">
                    <el-icon class="home-icon" @click="goHome">
                        <HomeFilled />
                    </el-icon>
                </el-tooltip>
                <el-tooltip :content="themeTooltip" placement="bottom" effect="light">
                    <el-button class="theme-toggle" link @click="toggleTheme">
                        <el-icon>
                            <Sunny v-if="isDark" />
                            <Moon v-else />
                        </el-icon>
                    </el-button>
                </el-tooltip>
                <el-dropdown popper-class="user-dropdown-menu">
                    <span class="user-info">
                        <el-avatar :size="36" :src="avatarUrl" />
                        <span class="user-name">{{ userInfo.nickname }}</span>
                    </span>
                    <template #dropdown>
                        <el-dropdown-menu>
                            <el-dropdown-item @click="goProfile">
                                <el-icon>
                                    <User />
                                </el-icon> 个人中心
                            </el-dropdown-item>
                            <el-dropdown-item divided @click="handleLogout">
                                <el-icon>
                                    <SwitchButton />
                                </el-icon> 退出登录
                            </el-dropdown-item>
                        </el-dropdown-menu>
                    </template>
                </el-dropdown>
            </div>
        </el-header>

        <!-- 主体内容区：左侧菜单 + 右侧内容（main + footer） -->
        <el-container class="page-body">
            <!-- 左侧菜单栏：当前模块下没有目录或菜单时不渲染 -->
            <el-aside v-if="showLeftMenu" :width="isCollapsed ? '64px' : '200px'" class="main-left"
                :class="{ 'is-collapsed': isCollapsed }">
                <el-menu router :default-active="$route.path" :unique-opened="true" background-color="transparent"
                    text-color="var(--radish-text-regular)" active-text-color="var(--radish-primary)" :collapse="isCollapsed"
                    :collapse-transition="false">
                    <template v-for="menu in leftMenus" :key="menu.path">
                        <el-sub-menu v-if="menu.children?.length" :index="menu.path">
                            <template #title>
                                <el-icon v-if="menu.icon">
                                    <component :is="menu.icon" />
                                </el-icon>
                                <span>{{ menu.name }}</span>
                            </template>
                            <el-menu-item v-for="child in menu.children" :key="child.path" :index="`${child.path}`">
                                <el-icon v-if="child.icon">
                                    <component :is="child.icon" />
                                </el-icon>
                                <span>{{ child.name }}</span>
                            </el-menu-item>
                        </el-sub-menu>

                        <el-menu-item v-else :index="menu.path">
                            <el-icon v-if="menu.icon">
                                <component :is="menu.icon" />
                            </el-icon>
                            <span>{{ menu.name }}</span>
                        </el-menu-item>
                    </template>
                </el-menu>
            </el-aside>

            <!-- 右侧内容区：main + footer 垂直排列 -->
            <el-container class="main-right-wrapper">
                <!-- 主内容区 -->
                <el-main class="main-right">
                    <module-tabs :tabs="cachedTabs" v-model:active-path="activePath" @switch="switchTab" @close="closeTab"
                        @close-other="closeOtherTabs" @close-all="closeAllTabs" />
                    <div class="router-view-wrapper">
                        <router-view v-slot="{ Component }">
                            <!-- key 必须是字符串: 用组件对象作 key 会导致 keep-alive 缓存永远不命中 -->
                            <keep-alive :include="cachedComponentNames">
                                <component :is="Component" :key="route.path" />
                            </keep-alive>
                        </router-view>
                    </div>
                </el-main>

                <!-- 底部页脚 -->
                <el-footer class="page-footer">
                    <div class="footer-content">
                        <span v-if="appConfig.footerText">{{ appConfig.footerText }}</span>
                    </div>
                </el-footer>
            </el-container>
        </el-container>

        <!-- 全局上传任务面板：关闭后仍可从顶栏图标重新打开，切页面不丢任务 -->
        <upload-task-panel />
    </el-container>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import {
    User,
    SwitchButton,
    Expand,
    Fold,
    HomeFilled,
    Bell,
    Upload,
    Sunny,
    Moon
} from '@element-plus/icons-vue'
import { clearCache } from '../utils/clearCache'
import { appConfig } from '@/config/app'
import { resetDynamicRoutes } from '@/router/routers'
import { UserInfoVO } from '@/types/login'
import { logouted } from '@/api/login'
import { ElTooltip, ElMessageBox, ElNotification } from 'element-plus'
import type { MenuItem } from '@/types/menu'
import { getMessageNumApi } from '@/api/message'
import { getLeftMenusApi } from '@/api/dashboard'
import ModuleTabs from './component/ModuleTabs.vue'
import TopModuleMenu from './component/TopModuleMenu.vue'
import { MENU_TYPE } from '@/config/systemConfig'
import { useRoute } from 'vue-router'
import { CachedTabsType } from '@/types/layout'
import { getWebSocketInstance } from '@/utils/websocket'
import { showMessage } from '@/utils/message'
import { WebsocketMessage } from '@/utils/websocketManager'
import { useAvatar } from '@/composables/useAvatar';
import { useUploadTasks } from '@/composables/useUploadTasks'
import { useTheme } from '@/composables/useTheme'
import UploadTaskPanel from '@/components/UploadTaskPanel.vue'

const router = useRouter()
const { avatarUrl, refreshAvatar } = useAvatar()
// 顶栏图标 / 红点 / 全局任务面板共用同一份上传队列
const { activeTaskCount, togglePanel, resetUploadTasks } = useUploadTasks()
const uploadTooltip = computed(() =>
    activeTaskCount.value > 0 ? `上传任务（${activeTaskCount.value} 个进行中）` : '上传任务'
)
const { theme, toggleTheme } = useTheme()
const isDark = computed(() => theme.value === 'dark')
const themeTooltip = computed(() => isDark.value ? '切换到浅色模式' : '切换到深色模式')
const route = useRoute()
const isCollapsed = ref(false)
// 未读消息数
const unreadCount = ref(5)
// 当前选择的菜单
const activePath = ref<string>(route.path)
// 菜单数据
const menuList = ref<MenuItem[]>([])
// 顶部只显示模块；左侧只渲染当前选中模块下的目录与菜单
const moduleMenus = computed(() => menuList.value.filter(menu => menu.type === MENU_TYPE.MODULE))
const activeModuleId = ref<string | null>(null)

// 扁平化菜单索引，便于按 parentId 向上追溯所属模块
const menuIndex = computed(() => {
  const byId = new Map<string, MenuItem>()
  const all: MenuItem[] = []
  const walk = (items: MenuItem[]) => {
    for (const item of items) {
      all.push(item)
      byId.set(item.id, item)
      if (item.children?.length) walk(item.children)
    }
  }
  walk(menuList.value)
  return { byId, all }
})

const getModuleIdOf = (menu: MenuItem, byId: Map<string, MenuItem>): string | null => {
  let current: MenuItem | undefined = menu
  const visited = new Set<string>()
  while (current) {
    if (current.type === MENU_TYPE.MODULE) return current.id
    const parentId = current.parentId
    if (!parentId || visited.has(parentId)) return null
    visited.add(parentId)
    current = byId.get(parentId)
  }
  return null
}

const leftMenus = computed<MenuItem[]>(() => {
  // 没有模块类型菜单时，兼容旧结构直接展示全部菜单
  if (!moduleMenus.value.length) return menuList.value
  const moduleId = activeModuleId.value
  if (!moduleId) return []
  const { byId, all } = menuIndex.value
  const items = all.filter(menu =>
    (menu.type === MENU_TYPE.DIRECTORY || menu.type === MENU_TYPE.MENU)
    && getModuleIdOf(menu, byId) === moduleId
  )
  // 按 parentId 重建两级树；父级未授权时自动提升为顶层，避免菜单丢失
  const nodeMap = new Map<string, MenuItem>()
  for (const item of items) nodeMap.set(item.id, { ...item, children: [] })
  const roots: MenuItem[] = []
  for (const item of items) {
    const node = nodeMap.get(item.id)!
    const parent = item.parentId ? nodeMap.get(item.parentId) : undefined
    if (parent) parent.children!.push(node)
    else roots.push(node)
  }
  return roots
})

// 当前模块下没有目录或菜单时，同时隐藏左侧菜单列与顶栏收起/展开图标
const showLeftMenu = computed(() => leftMenus.value.length > 0)

// 默认选中第一个模块；若当前路由命中某模块下的菜单，则自动切到该模块
const syncActiveModule = () => {
  const modules = moduleMenus.value
  if (!modules.length) {
    activeModuleId.value = null
    return
  }
  const { byId, all } = menuIndex.value
  const hit = all.find(menu => menu.path === route.path && menu.type !== MENU_TYPE.MODULE)
  if (hit) {
    const moduleId = getModuleIdOf(hit, byId)
    if (moduleId && modules.some(module => module.id === moduleId)) {
      activeModuleId.value = moduleId
      return
    }
  }
  if (!activeModuleId.value || !modules.some(module => module.id === activeModuleId.value)) {
    activeModuleId.value = modules[0].id
  }
}

watch([menuList, () => route.path], syncActiveModule, { immediate: true })

const handleModuleSelect = (menu: MenuItem) => {
  activeModuleId.value = menu.id
  if (menu.component) router.push(menu.path)
}

const cachedTabs = ref<CachedTabsType[]>([
    {
        path: route.path,
        title: route.meta.title as string,
        isClose: route.meta.isClose as boolean,
        visible: route.meta.visible as number
    }
])

// 用户信息
const userInfo: UserInfoVO = JSON.parse(sessionStorage.getItem('userInfo') || '');

const toggleCollapse = () => {
    isCollapsed.value = !isCollapsed.value
}

const switchTab = (path: string) => {
    router.push(path)
}

// 关闭标签
const closeTab = (path: string) => {
    const index = cachedTabs.value.findIndex(tab => tab.path === path)
    cachedTabs.value.splice(index, 1)

    if (activePath.value === path) {
        const nextTab = cachedTabs.value[index - 1] || cachedTabs.value[0]
        if (nextTab) {
            activePath.value = nextTab.path
            router.push({ path: nextTab.path })
        }
    }
}

// 关闭其他标签
const closeOtherTabs = (keepPath: string) => {
    cachedTabs.value = cachedTabs.value.filter(tab => tab.path === keepPath || !tab.isClose)
    activePath.value = keepPath
}

// 关闭全部标签
const closeAllTabs = () => {
    const homeTab = cachedTabs.value.find(tab => !tab.isClose)
    if (homeTab) {
        cachedTabs.value = [homeTab]
        activePath.value = homeTab.path
        router.push({ path: homeTab.path })
    }
}

// 当路由切换时自动添加 tab
watch(
    () => route.path,
    () => {
        const exists = cachedTabs.value.some(tab => (tab.path === route.path))
        if (route.meta.visible === 1 && !exists && route.meta.title) {
            cachedTabs.value.push({
                path: route.path,
                title: route.meta.title as string,
                isClose: route.meta.isClose as boolean,
                visible: route.meta.visible as number
            })
        }
        activePath.value = route.path
    },
    { immediate: true }
)

/**
 * keep-alive include 名单: 由"当前打开的标签页"推导各页面的组件名。
 * - 组件经 vue-router 懒加载首次解析后, record.components.default 即为 SFC 对象,
 *   其 name 来自 SFC 文件名(script setup 自动推断), 与 keep-alive 的 include 匹配规则一致。
 * - 懒加载函数尚未解析时取不到 name, 自动跳过(该页面也尚未被访问过)。
 * - 标签页关闭 => 名单移除对应组件名 => keep-alive 自动释放缓存, 重开为全新实例。
 */
const cachedComponentNames = computed<string[]>(() => {
    const names = new Set<string>()
    for (const tab of cachedTabs.value) {
        try {
            const matched = router.resolve(tab.path).matched
            const comp = matched[matched.length - 1]?.components?.default as any
            const name = comp && (comp.name || comp.__name)
            if (typeof name === 'string' && name) {
                names.add(name)
            }
        } catch {
            // 路由解析失败时忽略该标签
        }
    }
    return Array.from(names)
})

// 个人中心
const goProfile = () => {
    router.push('/profile')
}

// 退出登录
const logout = () => {
    // 清空上传队列，避免下一个账号看到上一账号的文件名与任务
    resetUploadTasks();
    const ws = getWebSocketInstance();
    ws.close();
    logouted().then(() => {
        // 移除按当前账号菜单注册的动态路由，否则换账号登录后会残留旧路由
        resetDynamicRoutes();
        clearCache();
        router.replace('/login');
        ws.close()
    });
}

// 退出登录确认
const handleLogout = async () => {
    try {
        await ElMessageBox.confirm(
            '确定要退出登录吗？',
            '提示',
            {
                confirmButtonText: '确定',
                cancelButtonText: '取消',
                type: 'warning'
            }
        )
        logout()
    } catch {
        // 用户取消退出
    }
}

// 首页
const goHome = () => {
    router.push('/');
}

// 组件挂载时加载菜单
const loadMenu = async () => {
    menuList.value = await getLeftMenusApi();
}

const handleMessageClick = async () => {
    // 跳转到消息界面
}

// 获取消息数量
const getMessageNum = async () => {
    unreadCount.value = await getMessageNumApi();
}

// 检测标签页中是否存在首页
const existDashboard = () => {
    if (!cachedTabs.value.some(item => item.path === '/dashboard')) {
        cachedTabs.value.unshift({
            path: '/dashboard',
            title: '首页',
            isClose: false,
            visible: 1
        })
    }
}

// 初始化websocket
const initWebsocket = async () => {
    const token = sessionStorage.getItem('Authorization')
    if (!token) return
    // 连接websocket
    const ws = getWebSocketInstance();
    ws.connect(token);
    ws.onForceLogout = (data: WebsocketMessage) => {
        resetUploadTasks()
        clearCache()
        router.push('/login')
        showMessage(data.msg, 'warning')
    };
    ws.refreshToken = (data: WebsocketMessage) => {
        const token = data.token;
        if (token) {
            sessionStorage.setItem('Authorization', token);
        }
    };
    ws.onWorkflowNotify = (data: WebsocketMessage) => {
        // 工作流待办/完成/驳回等通知，右上角桌面式提醒
        ElNotification({
            title: '工作流通知',
            message: data.msg,
            type: 'info',
            duration: 6000
        });
    };
}

onMounted(() => {
    loadMenu();
    getMessageNum();
    existDashboard();
    initWebsocket();
    refreshAvatar();
})
</script>

<style scoped>
.page-container {
    height: 100vh;
    overflow: hidden;
    background: var(--radish-bg-page);
}

/* ---------- 顶栏: 微灰白底 + 清晰分割线 ---------- */
.page-header {
    height: var(--radish-header-height);
    background: var(--radish-bg-bar);
    color: var(--radish-text-primary);
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 0 20px;
    border-bottom: 1px solid var(--radish-border);
}

/* ---------- 侧边栏: 微灰白底, 与内容区靠色阶+分割线区分 ---------- */
/* 滚动逻辑在 global.css: .main-left 定位容器 + 顶层菜单绝对定位自行滚动 */
.main-left {
    background: var(--radish-bg-bar);
    border-right: 1px solid var(--radish-border);
}

.main-right-wrapper {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    min-width: 0;
    min-height: 0;
}

/* flex 纵向子项默认 min-height:auto 会被内容撑开, 必须归零才能让内层滚动生效 */
.page-body {
    min-height: 0;
}

.main-right {
    flex: 1;
    display: flex;
    flex-direction: column;
    overflow: hidden;
    padding: 0;
    min-height: 0;
    background: var(--radish-bg-page);
}

.router-view-wrapper {
    flex: 1;
    padding: 10px;
    overflow-y: auto;
    overflow-x: hidden;
    min-height: 0;
}

.router-view {
    flex: 1;
    min-height: 0;
    overflow: hidden;
}

/* ---------- 页脚 ---------- */
.page-footer {
    height: var(--radish-footer-height);
    background: var(--radish-bg-bar);
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0 20px;
    border-top: 1px solid var(--radish-border);
}

.footer-content {
    text-align: center;
    font-size: var(--radish-font-xs);
    color: var(--radish-text-secondary);
}

:deep(.el-tabs__header) {
    margin-bottom: 5px;
    margin-top: 0px;
}

/* ---------- 顶栏元素 ---------- */
.header-left {
    display: flex;
    align-items: center;
    height: 100%;
    flex: 1 1 0;
    min-width: 0;
    padding: 10px 0;
}

/* 右侧图标组: 与左侧等宽，使中间的模块菜单在顶栏严格居中 */
.header-right {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    flex: 1 1 0;
    min-width: 0;
}

.logo {
    height: 32px;
    margin-right: 12px;
}

.system-name {
    font-size: var(--radish-font-lg);
    font-weight: 700;
    color: var(--radish-text-primary);
    letter-spacing: 0.03em;
}

.user-info {
    outline: none !important;
    display: flex;
    align-items: center;
    cursor: pointer;
    padding: 6px 12px;
    border-radius: var(--radish-radius-round);
    transition: background-color var(--radish-transition);
}

@media (hover: hover) {
    .user-info:hover {
        background: var(--radish-fill);
    }
}

.user-name {
    margin-left: 10px;
    font-size: var(--radish-font-base);
    color: var(--radish-text-primary);
}

/* ---------- 菜单样式 ---------- */
/* 只作用于顶层菜单: 若命中子菜单内联 ul, 会干扰 collapse-transition 的高度计算与过渡 */
.main-left > .el-menu {
    border-right: none;
    width: 100%;
    padding: 8px;
    transition: padding var(--radish-transition);
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
    border-radius: var(--radish-radius-sm);
    margin: 2px 0;
    height: 40px;
    line-height: var(--radish-leading-base);
    transition: background-color var(--radish-transition), color var(--radish-transition),
        padding var(--radish-transition);
}

:deep(.el-menu-tooltip__trigger) {
    transition: padding var(--radish-transition);
}

/* 子菜单项去掉上下 margin, 让 scrollHeight 计算精确, 展开/收起末帧不弹跳 */
:deep(.el-sub-menu .el-menu-item) {
    margin: 0;
}

/* Element Plus 漏了 collapse-transition-leave-active 的 max-height 过渡, 补齐避免收起瞬间跳变 */
:deep(.el-menu .el-menu.collapse-transition-enter-active),
:deep(.el-menu .el-menu.collapse-transition-leave-active) {
    transition: max-height var(--el-transition-duration) ease-in-out,
        padding-top var(--el-transition-duration) ease-in-out,
        padding-bottom var(--el-transition-duration) ease-in-out;
}

/* 折叠态 64px: 收紧左右内边距, 图标居中且不被裁切 */
.main-left.is-collapsed > .el-menu {
    padding-inline: 0;
}

.main-left.is-collapsed :deep(.el-menu-item),
.main-left.is-collapsed :deep(.el-sub-menu__title),
.main-left.is-collapsed :deep(.el-menu-tooltip__trigger) {
    padding-inline: 0 !important;
    justify-content: center;
}

@media (hover: hover) {
    :deep(.el-menu-item:hover),
    :deep(.el-sub-menu__title:hover) {
        background: var(--radish-border-light);
    }
}

:deep(.el-menu-item.is-active) {
    background: var(--radish-primary-light-9);
    font-weight: 600;
}

/* ---------- 顶栏图标 ---------- */
/* 上传入口: 进行中时在图标左上方显示小红点, 点击整块切换任务面板 */
.upload-entry {
    display: inline-flex;
    align-items: center;
    margin-right: 16px;
    cursor: pointer;
    vertical-align: middle;
}

.upload-icon {
    position: relative;
    font-size: var(--radish-font-xl);
    color: var(--radish-text-regular);
    transition: color var(--radish-transition);
}

@media (hover: hover) {
    .upload-entry:hover .upload-icon {
        color: var(--radish-primary);
    }
}

.home-icon {
    margin-right: 16px;
    font-size: var(--radish-font-xl);
    cursor: pointer;
    transition: color var(--radish-transition);
    color: var(--radish-text-regular);
    vertical-align: middle;
}

@media (hover: hover) {
    .home-icon:hover {
        color: var(--radish-primary);
    }
}

/* 明暗主题开关: 与顶栏图标保持同样的点击区域与颜色反馈 */
.theme-toggle {
    width: 32px;
    height: 32px;
    padding: 0;
    margin-right: 8px;
    font-size: var(--radish-font-xl);
    color: var(--radish-text-regular);
    vertical-align: middle;
}

@media (hover: hover) {
    .theme-toggle:hover {
        color: var(--radish-primary);
    }
}

/* 消息图标容器 */
.message-icon-wrapper {
    position: relative;
    display: inline-block;
    margin-right: 20px;
    vertical-align: middle;
}

/* 消息图标基础样式 */
.message-icon {
    font-size: var(--radish-font-xl);
    color: var(--radish-text-regular);
    cursor: pointer;
    transition: color var(--radish-transition);
    position: relative;
}

@media (hover: hover) {
    .message-icon:hover {
        color: var(--radish-primary);
    }
}

/* 顶栏图标小红点: 共用视觉规格, 消息在右上 / 上传在左上 */
.message-dot,
.upload-dot {
    position: absolute;
    top: -3px;
    width: 8px;
    height: 8px;
    background-color: var(--radish-danger);
    border-radius: 50%;
    border: 2px solid var(--radish-bg-card);
    box-sizing: border-box;
    animation: pulse 1.5s infinite;
}

.message-dot {
    right: -3px;
}

.upload-dot {
    left: -3px;
}

@keyframes pulse {
    0% {
        transform: scale(1);
    }

    50% {
        transform: scale(1.2);
    }

    100% {
        transform: scale(1);
    }
}

.collapse-icon {
    margin-right: 15px;
    font-size: var(--radish-font-xl);
    cursor: pointer;
    transition: color var(--radish-transition);
    color: var(--radish-text-regular);
}

@media (hover: hover) {
    .collapse-icon:hover {
        color: var(--radish-primary);
    }
}
</style>