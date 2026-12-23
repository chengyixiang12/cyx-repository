<template>
  <div class="register-page">
    <div class="register-deco register-deco--top"></div>
    <div class="register-deco register-deco--bottom"></div>

    <div class="register-content">
      <!-- 左侧：品牌 + 注册进度指引 -->
      <aside class="register-aside">
        <div class="aside-brand">
          <div class="brand-logo">{{ appConfig.logoText }}</div>
          <div class="brand-text">
            <h1>{{ appConfig.name }}</h1>
            <p>{{ appConfig.slogan }}</p>
          </div>
        </div>

        <div class="aside-intro">
          <h2>创建账号，开启你的工作台</h2>
          <p class="aside-intro__desc">只需四步，完成后即可使用全部功能</p>
          <ol class="aside-steps">
            <li v-for="(step, index) in steps" :key="step.key" class="aside-step"
              :class="{ 'is-active': index === activeStep, 'is-done': index < activeStep }">
              <span class="aside-step__dot">
                <el-icon v-if="index < activeStep"><Check /></el-icon>
                <template v-else>{{ index + 1 }}</template>
              </span>
              <span class="aside-step__text">
                <span class="aside-step__title">{{ step.title }}</span>
                <span class="aside-step__desc">{{ step.desc }}</span>
              </span>
            </li>
          </ol>
        </div>

        <div class="aside-foot">
          <span class="aside-tag">权限管理</span>
          <span class="aside-tag">AI 对话</span>
          <span class="aside-tag">实时监控</span>
        </div>
      </aside>

      <!-- 右侧：注册卡片 -->
      <div class="register-card">
        <div class="register-card__inner">
          <!-- 标题 -->
          <div class="register-header">
            <h2>创建账号</h2>
            <p>{{ currentStepDesc }}</p>
          </div>

          <!-- 步骤条 -->
          <el-steps :active="activeStep" finish-status="success" align-center class="register-steps">
            <el-step v-for="step in steps" :key="step.key" :title="step.title" />
          </el-steps>

          <!-- 步骤表单（带轻量淡入上移过渡） -->
          <div class="form-body">
            <transition name="step-fade" mode="out-in">
              <component :is="currentStepComponent" :key="activeStep" v-model="formData" @next="handleNext"
                @prev="handlePrev" @done="handleDone" />
            </transition>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, computed } from 'vue'
import { Check } from '@element-plus/icons-vue'
import StepUserInfo from './steps/StepUserInfo.vue'
import StepPassword from './steps/StepPassword.vue'
import StepVerify from './steps/StepVerify.vue'
import StepSuccess from './steps/StepSuccess.vue'
import type { RegisterDTO } from '@/types/register'
import { appConfig } from '@/config/app'

const steps = [
  { key: 'user', title: '用户信息', desc: '填写用户名、昵称与邮箱' },
  { key: 'password', title: '设置密码', desc: '设置 6-20 位登录密码' },
  { key: 'verify', title: '验证邮箱', desc: '输入邮箱收到的 6 位验证码' },
  { key: 'done', title: '完成注册', desc: '账号已创建，可前往登录' }
]

const activeStep = ref(0)

const formData = ref<RegisterDTO>({
  username: '',
  nickname: '',
  email: '',
  password: '',
  confirmPassword: '',
  verificationCode: ''
})

const currentStepComponent = computed(() => {
  return [StepUserInfo, StepPassword, StepVerify, StepSuccess][activeStep.value]
})

const currentStepDesc = computed(() => steps[activeStep.value]?.desc ?? '')

const handleNext = () => {
  if (activeStep.value < 3) activeStep.value++
}

const handlePrev = () => {
  if (activeStep.value > 0) activeStep.value--
}

const handleDone = () => {
  activeStep.value = 3
}
</script>

<style scoped>
/* ---------- 整页：全屏品牌渐变背景（与登录页同一视觉语言） ---------- */
.register-page {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 100vh;
  padding: 48px clamp(28px, 6vw, 112px);
  background: var(--radish-grad-brand);
  overflow: hidden;
}

.register-deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}

.register-deco--top {
  width: 460px;
  height: 460px;
  top: -170px;
  right: 10%;
}

.register-deco--bottom {
  width: 320px;
  height: 320px;
  bottom: -130px;
  left: 6%;
}

.register-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: clamp(40px, 7vw, 120px);
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
}

/* ---------- 左侧：品牌 + 注册进度指引 ---------- */
.register-aside {
  flex: 1;
  min-width: 0;
  max-width: 560px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: var(--radish-space-8);
  color: var(--radish-on-brand);
}

.aside-brand {
  display: flex;
  align-items: center;
  gap: var(--radish-space-4);
}

.brand-logo {
  width: 56px;
  height: 56px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-2xl);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-primary);
  background: var(--radish-on-brand);
  border-radius: var(--radish-radius-lg);
  box-shadow: 0 6px 16px rgba(15, 23, 42, 0.18);
}

.brand-text h1 {
  margin: 0 0 4px;
  font-size: var(--radish-font-3xl);
  font-weight: var(--radish-weight-semibold);
  line-height: var(--radish-leading-tight);
  letter-spacing: 0.01em;
}

.brand-text p {
  margin: 0;
  font-size: var(--radish-font-base);
  color: rgba(255, 255, 255, 0.8);
}

.aside-intro {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-2);
}

.aside-intro h2 {
  margin: 0;
  font-size: var(--radish-font-2xl);
  font-weight: var(--radish-weight-semibold);
  line-height: var(--radish-leading-tight);
  text-wrap: balance;
}

.aside-intro__desc {
  margin: 0;
  font-size: var(--radish-font-base);
  color: rgba(255, 255, 255, 0.8);
}

.aside-steps {
  margin: var(--radish-space-5) 0 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-3);
}

.aside-step {
  display: flex;
  align-items: center;
  gap: var(--radish-space-3);
  padding: 12px 16px;
  border-radius: var(--radish-radius-lg);
  background: rgba(255, 255, 255, 0.1);
  border: 1px solid rgba(255, 255, 255, 0.14);
  transition: background var(--radish-transition), border-color var(--radish-transition);
}

.aside-step.is-done {
  background: rgba(255, 255, 255, 0.14);
}

.aside-step.is-active {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.36);
}

.aside-step__dot {
  width: 26px;
  height: 26px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-semibold);
  border-radius: var(--radish-radius-round);
  color: rgba(255, 255, 255, 0.85);
  background: rgba(255, 255, 255, 0.16);
}

.aside-step.is-active .aside-step__dot,
.aside-step.is-done .aside-step__dot {
  color: var(--radish-primary);
  background: var(--radish-on-brand);
}

.aside-step__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.aside-step__title {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
}

.aside-step__desc {
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-tight);
  color: rgba(255, 255, 255, 0.72);
}

.aside-foot {
  display: flex;
  flex-wrap: wrap;
  gap: var(--radish-space-2);
}

.aside-tag {
  font-size: var(--radish-font-xs);
  padding: 5px 12px;
  border-radius: var(--radish-radius-round);
  color: rgba(255, 255, 255, 0.92);
  background: rgba(255, 255, 255, 0.14);
}

/* ---------- 右侧：注册卡片（垂直居中，靠右） ---------- */
.register-card {
  box-sizing: border-box;
  flex: 0 0 440px;
  width: 440px;
  margin-left: auto;
  padding: 36px 32px;
  background: var(--radish-bg-card);
  border-radius: var(--radish-radius-xl);
  box-shadow: 0 24px 56px rgba(15, 23, 42, 0.24);
}

.register-card__inner {
  width: 100%;
}

.register-header {
  text-align: center;
  margin-bottom: var(--radish-space-4);
}

.register-header h2 {
  margin: 4px 0 6px;
  color: var(--radish-text-primary);
  font-size: var(--radish-font-xl);
  letter-spacing: -0.01em;
  text-wrap: balance;
}

.register-header p {
  margin: 0;
  color: var(--radish-text-secondary);
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  text-wrap: pretty;
}

/* ---------- 步骤条：统一到品牌主色，弱化默认绿色 ---------- */
.register-steps {
  margin-bottom: var(--radish-space-5);
}

.register-steps :deep(.el-step__head.is-process),
.register-steps :deep(.el-step__head.is-success) {
  color: var(--radish-primary);
  border-color: var(--radish-primary);
}

.register-steps :deep(.el-step__head.is-wait) {
  color: var(--radish-text-placeholder);
  border-color: var(--radish-border);
}

.register-steps :deep(.el-step__icon) {
  width: 26px;
  height: 26px;
  font-size: var(--radish-font-xs);
}

.register-steps :deep(.el-step__line) {
  top: 12px;
  height: 2px;
  background-color: var(--radish-border);
}

.register-steps :deep(.el-step__title) {
  font-size: var(--radish-font-sm);
  line-height: 30px;
  font-weight: var(--radish-weight-normal);
}

.register-steps :deep(.el-step__title.is-process) {
  color: var(--radish-text-primary);
  font-weight: var(--radish-weight-semibold);
}

.register-steps :deep(.el-step__title.is-success) {
  color: var(--radish-text-regular);
}

/* ---------- 表单区：固定最小高度 + 垂直居中，避免步骤切换时卡片高度跳动 ---------- */
.form-body {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: 280px;
}

.register-card :deep(.el-form-item) {
  margin-bottom: 18px;
}

/* 步骤切换过渡：轻微上移淡入 */
.step-fade-enter-active,
.step-fade-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.step-fade-enter-from {
  opacity: 0;
  transform: translateY(8px);
}

.step-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

/* ---------- 窄屏：隐藏左侧品牌区，卡片居中 ---------- */
@media (max-width: 960px) {
  .register-page {
    justify-content: center;
    padding: 32px 20px;
  }

  .register-aside {
    display: none;
  }

  .register-card {
    flex: 0 0 auto;
    width: min(440px, 100%);
    margin: 0 auto;
    padding: 32px 24px;
  }
}
</style>
