<template>
  <div class="login-page">
    <div class="login-deco login-deco--top"></div>
    <div class="login-deco login-deco--bottom"></div>

    <div class="login-content">
      <!-- 左侧：品牌展示 + 系统公告 -->
      <aside class="login-aside">
        <div class="aside-brand">
          <div class="brand-logo">{{ appConfig.logoText }}</div>
          <div class="brand-text">
            <h1>{{ appConfig.name }}</h1>
            <p>{{ appConfig.slogan }}</p>
          </div>
        </div>

        <div class="aside-announce">
          <div class="announce-head">
            <span class="announce-head__title">系统公告</span>
            <span v-if="announcements.length" class="announce-head__badge">{{ announcements.length }} 条</span>
          </div>
          <div v-if="announcements.length" class="announce-list">
            <div v-for="(item, index) in announcements.slice(0, 4)" :key="index" class="announce-item">
              <div class="announce-item__title">{{ item.title || '公告' }}</div>
              <p v-if="item.context" class="announce-item__content">{{ item.context }}</p>
              <span v-if="item.publishTime" class="announce-item__time">{{ formatAnnounceDate(item.publishTime) }}</span>
            </div>
          </div>
          <div v-else class="announce-empty">
            <p class="announce-empty__title">暂无公告</p>
            <p class="announce-empty__desc">{{ appConfig.welcomeText }}</p>
          </div>
        </div>

        <div class="aside-foot">
          <span class="aside-tag">权限管理</span>
          <span class="aside-tag">AI 对话</span>
          <span class="aside-tag">实时监控</span>
        </div>
      </aside>

      <!-- 右侧：登录表单 -->
      <div class="login-card">
        <div class="login-card__inner">
          <!-- 登录标题 -->
          <div class="login-header">
            <h2>欢迎登录</h2>
            <p>请选择登录方式并输入信息</p>
          </div>
          <!-- 登录方式 Tabs 切换 -->
          <el-tabs v-model="currentLoginType" stretch class="login-tabs">
            <el-tab-pane label="密码登录" name="password" />
            <el-tab-pane label="邮箱验证码登录" name="email" />
          </el-tabs>
          <!-- 登录表单 -->
          <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" @submit.prevent="handleSubmit">
            <!-- 密码登录表单 -->
            <template v-if="currentLoginType === 'password'">
              <el-form-item prop="username">
                <el-input v-model="loginForm.username" placeholder="用户名/手机号" prefix-icon="User" size="large" />
              </el-form-item>

              <el-form-item prop="password">
                <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" prefix-icon="Lock" size="large"
                  show-password />
              </el-form-item>

              <el-form-item class="remember-item">
                <el-checkbox v-model="rememberMe">记住用户名</el-checkbox>
              </el-form-item>
            </template>

            <!-- 邮箱验证码登录表单 -->
            <template v-else>
              <el-form-item prop="email">
                <el-input v-model="loginForm.email" placeholder="请输入邮箱" prefix-icon="Message" size="large" />
              </el-form-item>

              <el-form-item prop="emailCaptcha">
                <div class="captcha-wrapper">
                  <el-input v-model="loginForm.emailCaptcha" placeholder="请输入验证码" prefix-icon="Key" size="large" />
                  <el-button @click="sendEmailCaptcha" :disabled="countdown > 0" size="large">
                    {{ countdown > 0 ? `${countdown}s 后重试` : '发送验证码' }}
                  </el-button>
                </div>
              </el-form-item>
            </template>

            <!-- 登录按钮 -->
            <el-form-item>
              <el-button type="primary" native-type="submit" :loading="loading" size="large" round class="login-btn">
                {{ loading ? '登录中…' : '立即登录' }}
              </el-button>
            </el-form-item>

            <!-- 注册引导 / 忘记密码 -->
            <div class="register-link">
              <el-link type="primary" @click="goToRegister">没有账号？前往注册</el-link>
              <el-divider direction="vertical" />
              <el-link type="info" @click="goToForgotPassword">忘记密码？</el-link>
            </div>

            <!-- 源码地址 -->
            <div class="source-link">
              <el-link href="https://github.com/chengyixiang12/cyx-repository/tree/for-update" target="_blank"
                :underline="false">
                <el-icon>
                  <Star />
                </el-icon>
                <span>源码地址</span>
              </el-link>
            </div>
          </el-form>
        </div>
      </div>
    </div>

    <!-- 安全验证弹窗：点击登录校验账号密码通过后才弹出 -->
    <el-dialog v-model="sliderDialogVisible" title="安全验证" width="360px" align-center class="slider-captcha-dialog"
      :close-on-click-modal="false" destroy-on-close @close="handleSliderDialogClose">
      <p class="slider-dialog__tip">请完成滑块拼图验证，通过后将自动登录</p>
      <SliderCaptcha v-if="sliderDialogVisible" v-model:verified="loginForm.sliderVerified"
        v-model:uuid="loginForm.uuid" @success="handleSliderSuccess" />
    </el-dialog>
  </div>
</template>


<script lang="ts" setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue';
import { isNavigationFailure, NavigationFailureType } from 'vue-router';
import { FormInstance, FormRules } from 'element-plus';
import { Star } from '@element-plus/icons-vue';
import { login, sendCaptchaApi, getLoginAnnouncementsApi } from '@/api/login';
import SliderCaptcha from '@/components/SliderCaptcha.vue';
import { getPublicKeyApi } from '@/api/auth';
import { RSAUtil } from '@/utils/rsa';
import { showMessage } from '@/utils/message';
import router, { resetDynamicRoutes, ensureRoutesReady } from '@/router/routers';
import { LoginDTO, LoginAnnouncementVO } from '@/types/login';
import { getUserInfoApi } from '@/api/user';
import FingerprintJS from '@fingerprintjs/fingerprintjs';
import { deviceType } from '@/common/global-config';
import { getRememberedUsername, setRememberedUsername, clearRememberedUsername } from '@/utils/remember';
import { appConfig } from '@/config/app';

const currentLoginType = ref<'password' | 'email'>('password');
const loginFormRef = ref<FormInstance>();
const loading = ref(false);
const countdown = ref(0);
const rememberMe = ref(false);
const sliderDialogVisible = ref(false);
const announcements = ref<LoginAnnouncementVO[]>([]);
let timer: number | null = null
let sliderSuccessTimer: number | null = null

const loginForm = ref({
  username: '',
  password: '',
  sliderVerified: false,
  email: '',
  emailCaptcha: '',
  loginMethod: 'password',
  uuid: '',
});

const loginRules = computed<FormRules>(() => {
  return currentLoginType.value === 'password'
    ? {
      username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
      password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
    }
    : {
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
      ],
      emailCaptcha: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
    };
});

const formatAnnounceDate = (value?: string | null) => {
  if (!value) return '';
  return value.slice(0, 10);
};

const loadAnnouncements = async () => {
  try {
    announcements.value = await getLoginAnnouncementsApi();
  } catch (error) {
    // 公告加载失败不影响登录
    console.error('获取登录公告失败:', error);
  }
};

const openSliderDialog = () => {
  if (sliderDialogVisible.value) return;
  // 每次打开都重置验证状态并重新拉取题目（滑块通过标记一次性消费）
  loginForm.value.sliderVerified = false;
  loginForm.value.uuid = '';
  sliderDialogVisible.value = true;
};

const clearSliderSuccessTimer = () => {
  if (sliderSuccessTimer) {
    window.clearTimeout(sliderSuccessTimer);
    sliderSuccessTimer = null;
  }
};

// 滑块验证通过：短暂展示“验证通过”后关闭弹窗并自动登录
const handleSliderSuccess = () => {
  clearSliderSuccessTimer();
  sliderSuccessTimer = window.setTimeout(() => {
    sliderSuccessTimer = null;
    sliderDialogVisible.value = false;
    void doLogin();
  }, 350);
};

// 弹窗关闭时取消尚未触发的自动登录
const handleSliderDialogClose = () => {
  clearSliderSuccessTimer();
};

const startCountdown = (seconds: number = 300) => {
  countdown.value = seconds
  if (timer) clearInterval(timer)
  timer = window.setInterval(() => {
    if (countdown.value > 0) {
      countdown.value--
    } else {
      if (timer) clearInterval(timer)
      timer = null
    }
  }, 1000)
}

const sendEmailCaptcha = async () => {
  if (!loginForm.value.email) {
    showMessage('请先输入邮箱地址', 'warning');
    return;
  }
  try {
    await sendCaptchaApi(loginForm.value.email);
    startCountdown();
  } catch (error) {
    // showMessage('发送验证码失败', 'error');
    console.error('获取验证码失败:', error);
  }
};

const goToRegister = () => {
  router.push('/register')
}

const goToForgotPassword = () => {
  router.push('/forgotPassword')
}

// 点击登录：先校验表单，密码登录通过后再弹出滑块弹窗
const handleSubmit = async () => {
  const valid = await loginFormRef.value?.validate().catch(() => false);
  if (!valid) return;

  if (currentLoginType.value === 'password') {
    openSliderDialog();
    return;
  }
  await doLogin();
};

const doLogin = async () => {
  try {
    loading.value = true;
    const loginParam: LoginDTO = {
      loginMethod: currentLoginType.value,
      deviceType: deviceType,
    };

    if (currentLoginType.value === 'password') {
      const publicKey = await getPublicKeyApi();
      loginParam.username = loginForm.value.username;
      loginParam.password = RSAUtil.encrypt(loginForm.value.password, publicKey);
      loginParam.uuid = loginForm.value.uuid;
    } else {
      loginParam.email = loginForm.value.email;
      loginParam.emailCaptcha = loginForm.value.emailCaptcha;
    }

    // 获取设备指纹
    const fp = await FingerprintJS.load();
    const result = await fp.get();
    loginParam.fingerprint = result.visitorId;
    sessionStorage.setItem('fingerprint', loginParam.fingerprint);

    const data = await login(loginParam);
    sessionStorage.setItem('Authorization', data.token);
    const userInfo = await getUserInfoApi();
    sessionStorage.setItem('userInfo', JSON.stringify(userInfo));
    // 记住用户名：仅在密码登录且用户勾选时保存，取消勾选则清除旧记录
    if (currentLoginType.value === 'password') {
      if (rememberMe.value) {
        setRememberedUsername(loginForm.value.username.trim());
      } else {
        clearRememberedUsername();
      }
    }
    // 清掉上一个账号可能残留的动态路由，保证路由表与新账号的菜单一致
    resetDynamicRoutes();
    // 先把动态路由按当前 token 加载就绪，再跳转。
    // 若把加载交给守卫隐式完成，多次登录时会出现「路由表还在异步注册、导航已放行」的竞态：
    // 地址栏被写成 /dashboard，但 router-view 仍渲染登录组件（控制台无任何报错）。
    await ensureRoutesReady(data.token);
    // replace 而非 push：登录成功后不应在历史里留下登录页，也避免 push 的重定向中间态。
    const navResult = await router.replace('/dashboard');
    // 等视图完成一次更新后再校验落地结果，避免只改了 URL、组件尚未切换就被判为成功。
    await nextTick();
    const navFailed = isNavigationFailure(
      navResult,
      NavigationFailureType.aborted | NavigationFailureType.cancelled
    ) || router.currentRoute.value.path !== '/dashboard';
    if (navFailed) {
      console.warn('[登录] 接口成功但导航未落到首页:', navResult, router.currentRoute.value.fullPath);
      // 兜底：强制再跳一次并替换历史，确保 URL 与视图都落到首页
      await router.replace('/dashboard');
      showMessage('登录成功', 'success');
    } else {
      showMessage('登录成功', 'success');
    }
  } catch (error) {
    console.error('登录失败:', error);
    if (currentLoginType.value === 'password') {
      // 滑块通过标记已被后端一次性消费，下次登录需重新验证
      loginForm.value.sliderVerified = false;
    }
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  // 回填已记住的用户名（仅密码登录场景）
  const remembered = getRememberedUsername();
  if (remembered) {
    loginForm.value.username = remembered;
    rememberMe.value = true;
  }
  void loadAnnouncements();
});

onBeforeUnmount(() => {
  clearSliderSuccessTimer();
});
</script>

<style scoped>
/* ---------- 整页：全屏品牌渐变背景 ---------- */
.login-page {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 100vh;
  padding: 48px clamp(28px, 6vw, 112px);
  background: var(--radish-grad-brand);
  overflow: hidden;
}

.login-deco {
  position: absolute;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.08);
  pointer-events: none;
}

.login-deco--top {
  width: 460px;
  height: 460px;
  top: -170px;
  right: 10%;
}

.login-deco--bottom {
  width: 320px;
  height: 320px;
  bottom: -130px;
  left: 6%;
}

.login-content {
  position: relative;
  z-index: 1;
  display: flex;
  align-items: center;
  gap: clamp(40px, 7vw, 120px);
  width: 100%;
  max-width: 1280px;
  margin: 0 auto;
}

/* ---------- 左侧：品牌 + 公告 ---------- */
.login-aside {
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

.aside-announce {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-3);
}

.announce-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.announce-head__title {
  font-size: var(--radish-font-md);
  font-weight: var(--radish-weight-semibold);
  letter-spacing: 0.02em;
}

.announce-head__badge {
  font-size: var(--radish-font-xs);
  padding: 2px 10px;
  border-radius: var(--radish-radius-round);
  color: rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.16);
}

.announce-list {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-3);
}

.announce-item {
  padding: 14px 16px;
  border-radius: var(--radish-radius-lg);
  background: rgba(255, 255, 255, 0.12);
  border: 1px solid rgba(255, 255, 255, 0.16);
  backdrop-filter: blur(4px);
  transition: background var(--radish-transition);
}

@media (hover: hover) {
  .announce-item:hover {
    background: rgba(255, 255, 255, 0.18);
  }
}

.announce-item__title {
  margin-bottom: 4px;
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.announce-item__content {
  margin: 0 0 6px;
  font-size: var(--radish-font-sm);
  line-height: 1.55;
  color: rgba(255, 255, 255, 0.82);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-all;
}

.announce-item__time {
  font-size: var(--radish-font-xs);
  color: rgba(255, 255, 255, 0.62);
}

.announce-empty {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: var(--radish-space-5);
  border-radius: var(--radish-radius-lg);
  background: rgba(255, 255, 255, 0.1);
  border: 1px dashed rgba(255, 255, 255, 0.28);
}

.announce-empty__title {
  margin: 0;
  font-size: var(--radish-font-md);
  font-weight: var(--radish-weight-medium);
}

.announce-empty__desc {
  margin: 0;
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  color: rgba(255, 255, 255, 0.8);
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

/* ---------- 右侧：登录卡片（垂直居中，靠右） ---------- */
.login-card {
  flex: 0 0 400px;
  width: 400px;
  margin-left: auto;
  padding: 40px 36px;
  background: var(--radish-bg-card);
  border-radius: var(--radish-radius-xl);
  box-shadow: 0 24px 56px rgba(15, 23, 42, 0.24);
}

.login-card__inner {
  width: 100%;
  max-width: 320px;
  margin: 0 auto;
}

.login-card .el-form-item {
  margin-bottom: 18px;
}

.login-tabs {
  margin-bottom: 16px;
}

.login-header {
  text-align: center;
  margin-bottom: 20px;
}

.login-header h2 {
  margin: 6px 0;
  color: var(--radish-text-primary);
  font-size: var(--radish-font-xl);
  letter-spacing: -0.01em;
  text-wrap: balance;
}

.login-header p {
  margin: 0;
  color: var(--radish-text-secondary);
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  text-wrap: pretty;
}

.captcha-wrapper {
  display: flex;
  gap: 10px;
  align-items: center;
}

.login-card .remember-item {
  margin-bottom: 4px;
}

.slider-dialog__tip {
  margin: 0 0 12px;
  text-align: center;
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}

.login-btn {
  width: 100%;
  margin-top: 6px;
}

.register-link {
  margin-top: 8px;
  text-align: center;
  font-size: var(--radish-font-sm);
  color: var(--radish-text-regular);
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
}

.source-link {
  margin-top: 12px;
  text-align: center;
  font-size: var(--radish-font-xs);
  opacity: 0.7;
  transition: opacity var(--radish-transition);
}

@media (hover: hover) {
  .source-link:hover {
    opacity: 1;
  }
}

.source-link .el-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: var(--radish-text-regular);
}

@media (hover: hover) {
  .source-link .el-link:hover {
    color: var(--radish-primary);
  }
}

/* 窄屏：隐藏左侧品牌公告区，登录卡片居中 */
@media (max-width: 960px) {
  .login-page {
    justify-content: center;
    padding: 32px 20px;
  }

  .login-aside {
    display: none;
  }

  .login-card {
    flex: 0 0 auto;
    width: min(400px, 100%);
    margin: 0 auto;
    padding: 36px 28px;
  }
}
</style>
