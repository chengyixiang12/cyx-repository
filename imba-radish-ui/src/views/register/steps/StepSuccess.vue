<template>
  <div class="success-container">
    <el-result
      icon="success"
      title="注册成功"
      :sub-title="subTitle"
    >
      <template #extra>
        <div class="success-extra">
          <p class="user-info-tip">
            欢迎你，{{ displayName }}
          </p>
          <div class="action-buttons">
            <el-button type="primary" round size="large" class="action-btn" @click="goToLogin">
              立即登录
            </el-button>
            <el-button round size="large" @click="goToHome">
              返回首页
            </el-button>
          </div>
          <div class="countdown-tip" v-if="countdown > 0">
            {{ countdown }} 秒后自动跳转登录页
          </div>
        </div>
      </template>
    </el-result>
  </div>
</template>

<script lang="ts" setup>
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import type { RegisterDTO } from '@/types/register'

const modelValue = defineModel<RegisterDTO>()

const router = useRouter()
const countdown = ref(5)
let timer: number | null = null

// 使用 computed 处理显示名称，避免模板中的类型问题
const displayName = computed(() => {
  return modelValue.value?.nickname || modelValue.value?.username || '新用户'
})

const subTitle = computed(() => {
  const email = modelValue.value?.email
  if (email) {
    return `恭喜您，账号已创建完成！验证邮件已发送至 ${email}，请注意查收。`
  }
  return '恭喜您，账号已创建完成！'
})

const goToLogin = () => {
  if (timer) clearInterval(timer)
  router.push('/login')
}

const goToHome = () => {
  if (timer) clearInterval(timer)
  router.push('/')
}

const startAutoRedirect = () => {
  timer = window.setInterval(() => {
    if (countdown.value > 1) {
      countdown.value--
    } else {
      if (timer) clearInterval(timer)
      goToLogin()
    }
  }, 1000)
}

onMounted(() => {
  startAutoRedirect()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.success-container {
  text-align: center;
}

/* 压缩 el-result 默认留白, 适配卡片尺寸 */
.success-container :deep(.el-result) {
  --el-result-padding: 4px 0;
  --el-result-icon-font-size: 56px;
  --el-result-title-font-size: var(--radish-font-xl);
  --el-result-title-margin-top: 10px;
  --el-result-subtitle-margin-top: 8px;
  --el-result-extra-margin-top: 16px;
}

.success-container :deep(.el-result__title p) {
  font-weight: var(--radish-weight-semibold);
}

.success-container :deep(.el-result__subtitle p) {
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  color: var(--radish-text-secondary);
}

.success-extra {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.user-info-tip {
  margin: 0 0 var(--radish-space-4);
  padding: 6px 16px;
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-primary);
  background: var(--radish-primary-light-9);
  border-radius: var(--radish-radius-round);
}

.action-buttons {
  display: flex;
  gap: var(--radish-space-3);
  justify-content: center;
  margin: 0 0 var(--radish-space-3);
}

.action-btn {
  min-width: 112px;
}

.countdown-tip {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.success-container :deep(.el-result__icon) {
  animation: bounceIn 0.6s ease;
}

@keyframes bounceIn {
  0% {
    transform: scale(0);
    opacity: 0;
  }

  50% {
    transform: scale(1.2);
  }

  100% {
    transform: scale(1);
    opacity: 1;
  }
}
</style>