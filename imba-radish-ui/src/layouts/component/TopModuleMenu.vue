<template>
  <el-menu mode="horizontal" :ellipsis="false" :default-active="activeMenuId" class="top-module-menu"
    background-color="transparent" text-color="var(--radish-text-regular)"
    active-text-color="var(--radish-primary)" @select="handleSelect">
    <el-menu-item v-for="menu in menus" :key="menu.id || menu.path || menu.name" :index="menu.id || menu.path || menu.name">
      <el-icon v-if="menu.icon">
        <component :is="menu.icon" />
      </el-icon>
      <span>{{ menu.name }}</span>
    </el-menu-item>
  </el-menu>
</template>

<script lang="ts" setup>
import { useRouter } from 'vue-router'
import type { MenuItem } from '@/types/menu'

const props = defineProps<{ menus: MenuItem[]; activeMenuId: string | null }>()
const emit = defineEmits<{ (e: 'select', menu: MenuItem): void }>()
const router = useRouter()

const handleSelect = (index: string) => {
  const menu = props.menus.find(item => (item.id || item.path || item.name) === index)
  if (!menu) return
  emit('select', menu)
  // 模块通常作为纯容器不配 component，此时只切换左侧菜单，不跳 404
  if (menu.component) router.push(menu.path)
}
</script>

<style scoped>
.top-module-menu {
  flex: 0 0 auto;
  height: 100%;
  border-bottom: none;
  background-color: transparent;
}

:deep(.el-menu-item) {
  height: 100%;
  line-height: var(--radish-header-height);
  border-bottom: none !important;
  padding-inline: 20px;
  font-size: var(--radish-font-base);
}

:deep(.el-menu-item.is-active) {
  border-bottom: none !important;
  font-weight: 600;
}
</style>
