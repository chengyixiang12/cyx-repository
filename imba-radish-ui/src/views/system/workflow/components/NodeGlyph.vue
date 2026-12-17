<template>
  <svg viewBox="0 0 24 24" aria-hidden="true">
    <template v-if="shape === 'event'">
      <circle cx="12" cy="12" r="8" class="mini-event" :class="`mini-${type}`" />
    </template>
    <template v-else-if="shape === 'gateway'">
      <polygon points="12,3 21,12 12,21 3,12" class="mini-gateway" />
      <path class="mini-symbol" :d="type === 'condition' ? 'M9 9l6 6M15 9l-6 6' : 'M12 8v8M8 12h8'" />
    </template>
    <template v-else>
      <rect x="3" y="6" width="18" height="12" rx="3" class="mini-task" />
      <circle cx="7" cy="10.5" r="1.4" class="mini-task-head" />
    </template>
  </svg>
</template>

<script setup lang="ts">
import { computed } from 'vue'

/**
 * 节点图形缩略图：把 DSL 节点类型映射成 BPMN 图形，
 * 与画布上的事件圆 / 网关菱形 / 任务矩形保持同一套视觉语言。
 * 颜色由父级 `color` 决定（走 currentColor），本组件只管形状。
 */
const props = defineProps<{ type: string }>()

const shape = computed<'event' | 'gateway' | 'task'>(() => {
  if (props.type === 'start' || props.type === 'end') return 'event'
  if (props.type === 'condition' || props.type === 'parallel') return 'gateway'
  return 'task'
})
</script>

<style scoped>
/* 尺寸交给使用方（palette 20px / 收起窄条 18px），这里只管形状与描边 */
svg {
  display: block;
}

.mini-event,
.mini-gateway,
.mini-task {
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linejoin: round;
}

/* 结束事件用粗圈，和画布上一致 */
.mini-end {
  stroke-width: 3;
}

.mini-symbol {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.6;
  stroke-linecap: round;
}

.mini-task-head {
  fill: currentColor;
  stroke: none;
}
</style>
