<!--
  统一返回按钮: 列表/详情页左上角入口 (拉长折返线条构成的纯图标长方形)
  ------------------------------------------------------------------
  用法:
    <GoBackButton />                         返回上一页
    <GoBackButton :to="{ name: 'dict' }" />  返回指定路由
    <GoBackButton label="返回" />            可选显示文字
  样式见 theme.css 全局 .go-back
-->
<template>
  <el-button class="go-back" :class="{ 'go-back--labeled': !!label }" :aria-label="label || '返回'"
    :title="label || '返回'" @click="handleGoBack">
    <el-icon>
      <svg width="1.7em" height="1em" viewBox="0 0 34 20" fill="none" stroke="currentColor"
        stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">
        <path d="M8 3L3 8l5 5M3 8h25a3 3 0 0 1 3 3v4a3 3 0 0 1-3 3H8" />
      </svg>
    </el-icon>
    <span v-if="label" class="go-back__label">{{ label }}</span>
  </el-button>
</template>

<script lang="ts" setup>
import { useRouter } from 'vue-router'
import type { RouteLocationRaw } from 'vue-router'

interface Props {
  /** 指定返回目标；不传则退回上一页 */
  to?: RouteLocationRaw
  /** 按钮文案，默认不显示 */
  label?: string
}

const props = withDefaults(defineProps<Props>(), {
  to: undefined,
  label: '',
})

const router = useRouter()

const handleGoBack = () => {
  if (props.to !== undefined) {
    router.push(props.to)
  } else {
    router.back()
  }
}
</script>
