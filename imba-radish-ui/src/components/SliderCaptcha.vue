<template>
  <div class="slider-captcha">
    <div ref="stageRef" class="slider-stage">
      <template v-if="meta && bgImage">
        <img class="slider-bg" :src="bgImage" alt="" draggable="false" />
        <img class="slider-piece" :class="{ 'is-dragging': dragging }" :src="pieceImage" :style="pieceStyle" alt=""
          draggable="false" />
        <button type="button" class="slider-refresh" title="换一张" :disabled="loading || dragging || shaking" @click="refresh">
          <el-icon><Refresh /></el-icon>
        </button>
      </template>
      <div v-if="loading || !meta" class="slider-stage__mask">加载中…</div>
    </div>

    <div class="slider-track" :class="{ 'is-success': verified, 'is-error': !!errorText, 'is-shaking': shaking }">
      <div class="slider-track__fill" :style="{ width: `${handleX + HANDLE_SIZE / 2}px` }"></div>
      <span class="slider-track__text">{{ trackText }}</span>
      <div class="slider-handle" :class="{ 'is-dragging': dragging }" :style="{ transform: `translateX(${handleX}px)` }"
        @pointerdown.prevent="onPointerDown" @pointermove="onPointerMove" @pointerup="onPointerUp"
        @pointercancel="onPointerUp">
        <el-icon v-if="verified"><Check /></el-icon>
        <el-icon v-else><ArrowRight /></el-icon>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { ArrowRight, Check, Refresh } from '@element-plus/icons-vue'
import { getSliderCaptcha, verifySliderCaptcha } from '@/api/login'
import { generateShortUuid } from '@/utils/uuid'
import type { SliderCaptchaVO } from '@/types/login'

const HANDLE_SIZE = 44

const props = defineProps<{
  verified: boolean
  uuid: string
}>()

const emit = defineEmits<{
  (e: 'update:verified', value: boolean): void
  (e: 'update:uuid', value: string): void
  (e: 'success'): void
}>()

const meta = ref<SliderCaptchaVO | null>(null)
const bgImage = ref('')
const pieceImage = ref('')
const loading = ref(false)
const dragging = ref(false)
const dragX = ref(0)
const errorText = ref('')
const shaking = ref(false)
const stageRef = ref<HTMLElement>()
const stageWidth = ref(320)

let startClientX = 0
let startDragX = 0
let failTimer: number | null = null
let resizeObserver: ResizeObserver | null = null

const verified = computed({
  get: () => props.verified,
  set: (value: boolean) => emit('update:verified', value),
})

// 画布逻辑像素 → 页面实际像素的缩放比例（窄屏自适应）
const scale = computed(() => {
  const canvasWidth = meta.value?.canvasWidth || 320
  return stageWidth.value > 0 ? stageWidth.value / canvasWidth : 1
})

// 拼图主体可拖动的最大距离（画布宽度 - 拼图主体宽度）
const maxDrag = computed(() => {
  if (!meta.value) return 0
  const bodyWidth = meta.value.pieceWidth - meta.value.piecePadding * 2
  const trackMax = (stageWidth.value - HANDLE_SIZE) / scale.value
  return Math.max(0, Math.min(meta.value.canvasWidth - bodyWidth, trackMax))
})

// 滑块位移（页面像素）
const handleX = computed(() => dragX.value * scale.value)

const pieceStyle = computed(() => {
  if (!meta.value) return {}
  const s = scale.value
  return {
    width: `${meta.value.pieceWidth * s}px`,
    height: `${meta.value.pieceHeight * s}px`,
    left: `${(dragX.value - meta.value.piecePadding) * s}px`,
    top: `${(meta.value.pieceY - meta.value.piecePadding) * s}px`,
  }
})

const trackText = computed(() => {
  if (verified.value) return '验证通过'
  if (errorText.value) return errorText.value
  if (loading.value) return '加载中…'
  return '向右拖动滑块完成拼图'
})

const clearFailTimer = () => {
  if (failTimer) {
    clearTimeout(failTimer)
    failTimer = null
  }
}

const refresh = async () => {
  if (loading.value) return
  clearFailTimer()
  verified.value = false
  dragging.value = false
  dragX.value = 0
  errorText.value = ''
  shaking.value = false
  loading.value = true
  const nextUuid = generateShortUuid()
  try {
    const data = await getSliderCaptcha(nextUuid)
    meta.value = data
    bgImage.value = data.bgImage
    pieceImage.value = data.pieceImage
    emit('update:uuid', nextUuid)
  } catch (error) {
    // 后端返回 msg 时直接展示，不做二次提示
    errorText.value = error instanceof Error && error.message ? error.message : '验证码加载失败，请点击刷新'
  } finally {
    loading.value = false
  }
}

const onPointerDown = (event: PointerEvent) => {
  if (verified.value || loading.value || shaking.value || errorText.value || !meta.value) return
  dragging.value = true
  startClientX = event.clientX
  startDragX = dragX.value
  errorText.value = ''
  ;(event.currentTarget as HTMLElement).setPointerCapture(event.pointerId)
}

const onPointerMove = (event: PointerEvent) => {
  if (!dragging.value) return
  const logicalX = startDragX + (event.clientX - startClientX) / scale.value
  dragX.value = Math.min(Math.max(logicalX, 0), maxDrag.value)
}

const onPointerUp = async (event: PointerEvent) => {
  if (!dragging.value) return
  dragging.value = false
  const target = event.currentTarget as HTMLElement
  if (target.hasPointerCapture(event.pointerId)) {
    target.releasePointerCapture(event.pointerId)
  }
  if (dragX.value < 3) {
    dragX.value = 0
    return
  }
  loading.value = true
  try {
    await verifySliderCaptcha(props.uuid, Math.round(dragX.value))
    verified.value = true
    errorText.value = ''
    emit('success')
  } catch (error) {
    errorText.value = error instanceof Error && error.message ? error.message : '验证失败，请重试'
    shaking.value = true
    // 服务端失败即删除缺口坐标缓存，需要重新拉一张图；
    // 延时需大于 getSliderCaptcha 的 @AccessControl 1 秒窗口，避免自动刷新被限流
    failTimer = window.setTimeout(() => {
      shaking.value = false
      void refresh()
    }, 1200)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (stageRef.value) {
    stageWidth.value = stageRef.value.clientWidth || 320
    resizeObserver = new ResizeObserver((entries) => {
      const width = entries[0]?.contentRect.width
      if (width) stageWidth.value = width
    })
    resizeObserver.observe(stageRef.value)
  }
  void refresh()
})

onBeforeUnmount(() => {
  clearFailTimer()
  resizeObserver?.disconnect()
})

defineExpose({ refresh })
</script>

<style scoped>
.slider-captcha {
  width: 100%;
  box-sizing: border-box;
  overflow: hidden;
  user-select: none;
}

.slider-stage {
  position: relative;
  box-sizing: border-box;
  width: 100%;
  aspect-ratio: 2 / 1;
  border-radius: var(--radish-radius-sm);
  border: 1px solid var(--radish-border-light);
  background: var(--radish-fill);
  overflow: hidden;
}

.slider-bg {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.slider-piece {
  position: absolute;
  pointer-events: none;
  filter: drop-shadow(0 2px 3px rgba(0, 0, 0, 0.28));
}

.slider-piece:not(.is-dragging) {
  transition: left 0.18s ease;
}

.slider-refresh {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 28px;
  height: 28px;
  padding: 0;
  border: none;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-md);
  color: var(--radish-text-regular);
  background: color-mix(in srgb, var(--radish-bg-card) 86%, transparent);
  cursor: pointer;
  transition: color var(--radish-transition), background-color var(--radish-transition);
}

.slider-refresh:hover:not(:disabled) {
  color: var(--radish-primary);
  background: var(--radish-bg-card);
}

.slider-refresh:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.slider-stage__mask {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  background: color-mix(in srgb, var(--radish-fill) 78%, transparent);
}

.slider-track {
  position: relative;
  box-sizing: border-box;
  height: 40px;
  margin-top: 10px;
  border-radius: var(--radish-radius-sm);
  border: 1px solid var(--radish-border);
  background: var(--radish-fill);
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.slider-track.is-error {
  border-color: var(--radish-danger);
  animation: slider-shake 0.4s ease;
}

.slider-track__fill {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: var(--radish-primary-light-8);
}

.slider-track.is-success .slider-track__fill {
  background: var(--radish-success-light);
}

.slider-track__text {
  position: relative;
  z-index: 1;
  min-width: 0;
  max-width: 100%;
  padding: 0 8px;
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.slider-track.is-success .slider-track__text {
  color: var(--radish-success);
  font-weight: 500;
}

.slider-track.is-error .slider-track__text {
  color: var(--radish-danger);
}

.slider-handle {
  position: absolute;
  box-sizing: border-box;
  left: 0;
  top: 0;
  z-index: 2;
  width: 44px;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-xl);
  color: var(--radish-primary);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius-sm);
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.12);
  cursor: grab;
  touch-action: none;
  transition: transform 0.2s ease, border-color 0.2s ease, color 0.2s ease, box-shadow 0.2s ease;
}

.slider-handle.is-dragging {
  cursor: grabbing;
  transition: none;
  border-color: var(--radish-primary-light-5);
  box-shadow: 0 3px 10px var(--radish-primary-ring);
}

.slider-track.is-success .slider-handle {
  color: var(--radish-success);
  border-color: var(--radish-success);
  cursor: default;
  transition: transform 0.2s ease, border-color 0.2s ease, color 0.2s ease;
}

@keyframes slider-shake {
  0%, 100% { transform: translateX(0); }
  20% { transform: translateX(-6px); }
  40% { transform: translateX(6px); }
  60% { transform: translateX(-4px); }
  80% { transform: translateX(4px); }
}
</style>
