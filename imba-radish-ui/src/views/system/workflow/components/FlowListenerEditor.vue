<template>
  <div class="listener-editor">
    <div v-if="list.length === 0" class="listener-empty">
      未配置。流程流转到此处时不会执行任何业务方法。
    </div>

    <div v-for="(item, index) in list" :key="index" class="listener-item">
      <div class="listener-line">
        <el-select
          :model-value="item.event"
          size="small"
          class="grow"
          placeholder="事件"
          @update:model-value="update(index, { event: $event })"
        >
          <el-option v-for="option in events" :key="option.value" :label="option.label" :value="option.value" />
        </el-select>
        <el-button link type="danger" :icon="Delete" title="移除" @click="remove(index)" />
      </div>

      <el-select
        :model-value="item.bean"
        size="small"
        class="grow"
        filterable
        allow-create
        default-first-option
        placeholder="Spring Bean 名，可直接输入"
        @update:model-value="update(index, { bean: $event })"
      >
        <el-option v-for="option in options" :key="option.name" :label="option.name" :value="option.name">
          <span class="opt-name">{{ option.name }}</span>
          <span v-if="option.description" class="opt-desc">{{ option.description }}</span>
        </el-option>
      </el-select>

      <el-input
        :model-value="item.method"
        size="small"
        placeholder="方法名（留空调用 onEvent）"
        @update:model-value="update(index, { method: $event })"
      />

      <el-checkbox
        :model-value="item.ignoreError !== false"
        size="small"
        @update:model-value="update(index, { ignoreError: $event === true })"
      >
        异常不阻断流程
      </el-checkbox>
    </div>

    <el-button size="small" plain :icon="Plus" class="listener-add" @click="add">添加监听</el-button>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { Delete, Plus } from '@element-plus/icons-vue'
import type { FlowListenerDef, WfListenerOptionVO } from '@/types/process'

const props = defineProps<{
  /** 监听配置列表（v-model） */
  modelValue?: FlowListenerDef[]
  /** 当前挂载位置可用的事件 */
  events: { label: string; value: string }[]
  /** 可选的监听器 Bean */
  options: WfListenerOptionVO[]
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', value: FlowListenerDef[]): void
  (e: 'change'): void
}>()

const list = computed(() => props.modelValue ?? [])

/** 只做不可变更新：整条替换后回传，父组件的 v-model 与 dirty 标记都会跟着走 */
function update(index: number, patch: Partial<FlowListenerDef>) {
  emit(
    'update:modelValue',
    list.value.map((item, i) => (i === index ? { ...item, ...patch } : item))
  )
  emit('change')
}

function add() {
  emit('update:modelValue', [
    ...list.value,
    { event: props.events[0]?.value, bean: '', method: '', ignoreError: true }
  ])
  emit('change')
}

function remove(index: number) {
  emit(
    'update:modelValue',
    list.value.filter((_, i) => i !== index)
  )
  emit('change')
}
</script>

<style scoped>
.listener-editor {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-2);
}

.listener-empty {
  padding: var(--radish-space-2);
  font-size: var(--radish-font-xs);
  line-height: 1.5;
  color: var(--radish-text-secondary);
  background: var(--radish-fill);
  border-radius: var(--radish-radius-sm);
}

.listener-item {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-1);
  padding: var(--radish-space-2);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-sm);
}

.listener-line {
  display: flex;
  gap: var(--radish-space-1);
  align-items: center;
}

.grow {
  flex: 1;
  min-width: 0;
}

.listener-add {
  align-self: flex-start;
}

.opt-name {
  margin-right: var(--radish-space-2);
}

.opt-desc {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}
</style>
