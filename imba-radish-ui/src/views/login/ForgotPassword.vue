<template>
  <div class="forgot-page">
    <div class="forgot-deco forgot-deco--top"></div>
    <div class="forgot-deco forgot-deco--bottom"></div>

    <div class="forgot-content">
      <!-- 左侧：品牌 + 重置进度指引 -->
      <aside class="forgot-aside">
        <div class="aside-brand">
          <div class="brand-logo">{{ appConfig.logoText }}</div>
          <div class="brand-text">
            <h1>{{ appConfig.name }}</h1>
            <p>{{ appConfig.slogan }}</p>
          </div>
        </div>

        <div class="aside-intro">
          <h2>两步找回账号，重新登录工作台</h2>
          <p class="aside-intro__desc">验证注册邮箱后即可设置新的登录密码</p>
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
          <span class="aside-tag">邮箱验证</span>
          <span class="aside-tag">密码加密</span>
          <span class="aside-tag">账号安全</span>
        </div>
      </aside>

      <!-- 右侧：重置密码卡片 -->
      <div class="forgot-card">
        <div class="forgot-card__inner">
          <div class="forgot-header">
            <h2>重置密码</h2>
            <p>{{ activeStep === 0 ? '通过注册邮箱验证身份' : '请设置新的登录密码' }}</p>
          </div>

          <el-steps :active="activeStep" finish-status="success" align-center class="forgot-steps">
            <el-step v-for="step in steps" :key="step.key" :title="step.title" />
          </el-steps>

          <div class="form-body">
            <transition name="step-fade" mode="out-in">
              <!-- 第一步：验证邮箱 -->
              <el-form v-if="!emailVerified" key="verify" ref="formRef" :model="form" :rules="rules" label-position="top"
                @submit.prevent="handleSubmit">
                <el-form-item prop="email">
                  <el-input v-model="form.email" placeholder="请输入注册邮箱" prefix-icon="Message" size="large" />
                </el-form-item>

                <el-form-item prop="verificationCode">
                  <div class="captcha-wrapper">
                    <el-input v-model="form.verificationCode" placeholder="请输入邮箱验证码" prefix-icon="Key" size="large"
                      maxlength="6" class="captcha-input" />
                    <el-button class="send-btn" size="large" @click="sendCaptcha" :disabled="countdown > 0">
                      {{ countdown > 0 ? `${countdown}s 后重试` : '发送验证码' }}
                    </el-button>
                  </div>
                </el-form-item>

                <el-form-item class="submit-item">
                  <el-button type="primary" native-type="submit" :loading="verifying" size="large" round class="submit-btn">
                    {{ verifying ? '验证中…' : '下一步' }}
                  </el-button>
                </el-form-item>
              </el-form>

              <!-- 第二步：设置新密码 -->
              <el-form v-else key="reset" ref="formRef" :model="form" :rules="rules" label-position="top"
                @submit.prevent="handleSubmit">
                <div class="verified-tip">
                  <el-icon class="verified-tip__icon"><CircleCheckFilled /></el-icon>
                  <span>邮箱 {{ form.email }} 验证通过，请设置新密码</span>
                </div>

                <el-form-item prop="password">
                  <el-input v-model="form.password" type="password" placeholder="请输入新密码（6-20位）" prefix-icon="Lock"
                    size="large" show-password />
                </el-form-item>

                <el-form-item prop="confirmPassword">
                  <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入新密码" prefix-icon="Lock"
                    size="large" show-password />
                </el-form-item>

                <el-form-item class="submit-item">
                  <el-button type="primary" native-type="submit" :loading="submitting" size="large" round class="submit-btn">
                    {{ submitting ? '提交中…' : '重置密码' }}
                  </el-button>
                </el-form-item>
              </el-form>
            </transition>
          </div>

          <div class="back-link">
            <el-link type="primary" @click="router.push('/login')">
              <el-icon><ArrowLeft /></el-icon>
              返回登录
            </el-link>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { ref, reactive, computed, onUnmounted } from 'vue';
import type { FormInstance, FormRules } from 'element-plus';
import { ArrowLeft, Check, CircleCheckFilled } from '@element-plus/icons-vue';
import { ElMessage } from 'element-plus';
import { sendForgotPasswordCaptchaApi, forgotPasswordApi } from '@/api/login';
import { getPublicKeyApi } from '@/api/auth';
import { RSAUtil } from '@/utils/rsa';
import router from '@/router/routers';
import { appConfig } from '@/config/app';

const steps = [
  { key: 'verify', title: '验证邮箱', desc: '输入注册邮箱收到的 6 位验证码' },
  { key: 'reset', title: '设置新密码', desc: '设置 6-20 位新的登录密码' }
];

const formRef = ref<FormInstance>();
const emailVerified = ref(false);
const verifying = ref(false);
const submitting = ref(false);
const countdown = ref(0);
let timer: number | null = null;

const activeStep = computed(() => (emailVerified.value ? 1 : 0));

const form = reactive({
  email: '',
  verificationCode: '',
  password: '',
  confirmPassword: ''
});

const validateConfirmPassword = (_rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请再次输入新密码'));
  } else if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'));
  } else {
    callback();
  }
};

const rules = computed<FormRules>(() => {
  const base: FormRules = {
    email: [
      { required: true, message: '请输入邮箱', trigger: 'blur' },
      { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
    ],
    verificationCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
  };
  if (emailVerified.value) {
    base.password = [
      { required: true, message: '请输入新密码', trigger: 'blur' },
      { min: 6, max: 20, message: '密码长度在6到20个字符之间', trigger: 'blur' }
    ];
    base.confirmPassword = [
      { required: true, message: '请再次输入新密码', trigger: 'blur' },
      { validator: validateConfirmPassword, trigger: 'blur' }
    ];
  }
  return base;
});

const startCountdown = (seconds: number = 60) => {
  countdown.value = seconds;
  if (timer) clearInterval(timer);
  timer = window.setInterval(() => {
    if (countdown.value > 0) {
      countdown.value--;
    } else {
      clearInterval(timer!);
      timer = null;
    }
  }, 1000);
};

const sendCaptcha = async () => {
  if (!form.email) {
    ElMessage.warning('请先输入邮箱地址');
    return;
  }
  try {
    const msg = await sendForgotPasswordCaptchaApi(form.email);
    startCountdown();
    ElMessage.success(msg || '验证码已发送，请留意您的邮箱');
  } catch (error) {
    console.error('发送验证码失败:', error);
  }
};

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) return;

  if (!emailVerified.value) {
    // 第一步只校验邮箱和验证码格式，真实验证放到重置接口（验证码一次性）
    emailVerified.value = true;
    return;
  }

  try {
    submitting.value = true;
    const publicKey = await getPublicKeyApi();
    const encrypted = RSAUtil.encrypt(form.password, publicKey);
    const msg = await forgotPasswordApi(form.email, form.verificationCode, encrypted);
    ElMessage.success(msg || '密码重置成功，请使用新密码登录');
    router.push('/login');
  } catch (error: any) {
    console.error('重置密码失败:', error);
    // 验证码错误/过期时退回第一步，让用户重新输入
    if (error?.message?.includes('验证码')) {
      emailVerified.value = false;
    }
  } finally {
    submitting.value = false;
  }
};

onUnmounted(() => {
  if (timer) clearInterval(timer);
});
</script>

<style scoped>
/* ---------- 整页：全屏品牌渐变背景（与登录/注册页同一视觉语言） ---------- */
.forgot-page {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 100vh;
  padding: 48px clamp(28px, 6vw, 112px);
  background: var(--radish-grad-brand);
  overflow: hidden;
}

.forgot-deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}

.forgot-deco--top {
  width: 460px;
  height: 460px;
  top: -170px;
  right: 10%;
}

.forgot-deco--bottom {
  width: 320px;
  height: 320px;
  bottom: -130px;
  left: 6%;
}

.forgot-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: clamp(40px, 7vw, 120px);
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
}

/* ---------- 左侧：品牌 + 重置进度指引 ---------- */
.forgot-aside {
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

/* ---------- 右侧：重置密码卡片（垂直居中，靠右） ---------- */
.forgot-card {
  box-sizing: border-box;
  flex: 0 0 420px;
  width: 420px;
  margin-left: auto;
  padding: 36px 32px;
  background: var(--radish-bg-card);
  border-radius: var(--radish-radius-xl);
  box-shadow: 0 24px 56px rgba(15, 23, 42, 0.24);
}

.forgot-card__inner {
  width: 100%;
}

.forgot-header {
  text-align: center;
  margin-bottom: var(--radish-space-4);
}

.forgot-header h2 {
  margin: 4px 0 6px;
  color: var(--radish-text-primary);
  font-size: var(--radish-font-xl);
  letter-spacing: -0.01em;
  text-wrap: balance;
}

.forgot-header p {
  margin: 0;
  color: var(--radish-text-secondary);
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  text-wrap: pretty;
}

/* ---------- 步骤条：统一到品牌主色 ---------- */
.forgot-steps {
  margin-bottom: var(--radish-space-5);
}

.forgot-steps :deep(.el-step__head.is-process),
.forgot-steps :deep(.el-step__head.is-success) {
  color: var(--radish-primary);
  border-color: var(--radish-primary);
}

.forgot-steps :deep(.el-step__head.is-wait) {
  color: var(--radish-text-placeholder);
  border-color: var(--radish-border);
}

.forgot-steps :deep(.el-step__icon) {
  width: 26px;
  height: 26px;
  font-size: var(--radish-font-xs);
}

.forgot-steps :deep(.el-step__line) {
  top: 12px;
  height: 2px;
  background-color: var(--radish-border);
}

.forgot-steps :deep(.el-step__title) {
  font-size: var(--radish-font-sm);
  line-height: 30px;
  font-weight: var(--radish-weight-normal);
}

.forgot-steps :deep(.el-step__title.is-process) {
  color: var(--radish-text-primary);
  font-weight: var(--radish-weight-semibold);
}

.forgot-steps :deep(.el-step__title.is-success) {
  color: var(--radish-text-regular);
}

/* ---------- 表单区：固定最小高度，避免步骤切换时卡片高度跳动 ---------- */
.form-body {
  display: flex;
  flex-direction: column;
  justify-content: center;
  min-height: 244px;
}

.forgot-card :deep(.el-form-item) {
  margin-bottom: 18px;
}

.forgot-card :deep(.submit-item) {
  margin-bottom: 0;
}

.captcha-wrapper {
  display: flex;
  gap: var(--radish-space-3);
  width: 100%;
}

.captcha-input {
  flex: 1;
  min-width: 0;
}

.send-btn {
  flex-shrink: 0;
  min-width: 104px;
}

.verified-tip {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  margin-bottom: 18px;
  padding: 10px 14px;
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  color: var(--radish-success);
  background: var(--radish-success-light);
  border-radius: var(--radish-radius);
}

.verified-tip__icon {
  flex-shrink: 0;
  font-size: var(--radish-font-md);
}

.submit-btn {
  width: 100%;
  margin-top: 6px;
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

.back-link {
  margin-top: var(--radish-space-4);
  padding-top: var(--radish-space-4);
  border-top: 1px solid var(--radish-border-light);
  text-align: center;
  font-size: var(--radish-font-sm);
}

.back-link .el-link {
  font-size: var(--radish-font-sm);
}

/* ---------- 窄屏：隐藏左侧品牌区，卡片居中 ---------- */
@media (max-width: 960px) {
  .forgot-page {
    justify-content: center;
    padding: 32px 20px;
  }

  .forgot-aside {
    display: none;
  }

  .forgot-card {
    flex: 0 0 auto;
    width: min(420px, 100%);
    margin: 0 auto;
    padding: 32px 24px;
  }
}
</style>
