<template>
  <div class="login-container">
    <div class="login-card">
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
      <el-form ref="loginFormRef" :model="loginForm" :rules="loginRules" @submit.prevent="handleLogin">
        <!-- 密码登录表单 -->
        <template v-if="currentLoginType === 'password'">
          <el-form-item prop="username">
            <el-input v-model="loginForm.username" placeholder="用户名/手机号" prefix-icon="User" size="large" />
          </el-form-item>

          <el-form-item prop="password">
            <el-input v-model="loginForm.password" type="password" placeholder="请输入密码" prefix-icon="Lock" size="large"
              show-password />
          </el-form-item>

          <el-form-item prop="graphicsCaptcha">
            <div class="captcha-wrapper">
              <el-input v-model="loginForm.graphicsCaptcha" placeholder="验证码" prefix-icon="Picture" size="large" />
              <div class="captcha-img" @click="refreshCaptcha">
                <img v-if="captchaUrl" :src="captchaUrl" alt="验证码" />
                <span v-else class="captcha-loading">加载中…</span>
              </div>
            </div>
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
</template>


<script lang="ts" setup>
import { ref, computed, onMounted, nextTick } from 'vue';
import { isNavigationFailure, NavigationFailureType } from 'vue-router';
import { FormInstance, FormRules } from 'element-plus';
import { Star } from '@element-plus/icons-vue';
import { getGraphicCaptcha, login, sendCaptchaApi } from '@/api/login';
import { getPublicKeyApi } from '@/api/auth';
import { RSAUtil } from '@/utils/rsa';
import { showMessage } from '@/utils/message';
import router, { resetDynamicRoutes, ensureRoutesReady } from '@/router/routers';
import { LoginDTO } from '@/types/login';
import { getUserInfoApi } from '@/api/user';
import FingerprintJS from '@fingerprintjs/fingerprintjs';
import { deviceType } from '@/common/global-config';
import { getRememberedUsername, setRememberedUsername, clearRememberedUsername } from '@/utils/remember';

const currentLoginType = ref<'password' | 'email'>('password');
const loginFormRef = ref<FormInstance>();
const loading = ref(false);
const captchaUrl = ref('');
const countdown = ref(0);
const rememberMe = ref(false);
let timer: number | null = null

const loginForm = ref({
  username: '',
  password: '',
  graphicsCaptcha: '',
  email: '',
  emailCaptcha: '',
  loginMethod: 'password',
  uuid: '',
});

const loginRules = computed<FormRules>(() => {
  return currentLoginType.value === 'password'
    ? {
      username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
      password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
      graphicsCaptcha: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
    }
    : {
      email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        { type: 'email', message: '邮箱格式不正确', trigger: 'blur' }
      ],
      emailCaptcha: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
    };
});

const refreshCaptcha = async () => {
  try {
    const { blob, uuid } = await getGraphicCaptcha(loginForm.value.uuid);
    loginForm.value.uuid = uuid;
    captchaUrl.value = URL.createObjectURL(blob);
  } catch (error) {
    console.error('获取验证码失败:', error);
  }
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

const handleLogin = async () => {
  try {
    const valid = await loginFormRef.value?.validate();
    if (!valid) return;

    loading.value = true;
    const loginParam: LoginDTO = {
      loginMethod: currentLoginType.value,
      deviceType: deviceType,
    };

    if (currentLoginType.value === 'password') {
      const publicKey = await getPublicKeyApi();
      loginParam.username = loginForm.value.username;
      loginParam.password = RSAUtil.encrypt(loginForm.value.password, publicKey);
      loginParam.graphicsCaptcha = loginForm.value.graphicsCaptcha;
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
    if (currentLoginType.value === 'password') refreshCaptcha();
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
  if (currentLoginType.value === 'password') refreshCaptcha();
});
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, var(--radish-primary-light-9) 0%, var(--radish-primary-light-8) 45%, var(--radish-deco-purple) 100%);
  padding: 20px;
}

.login-card {
  width: 100%;
  max-width: 420px;
  padding: 40px;
  background: white;
  border-radius: var(--radish-radius-xl);
  box-shadow: 0 10px 25px rgba(0, 0, 0, 0.1);
}

.login-card .el-form-item {
  margin-bottom: 20px;
}

.login-tabs {
  margin-bottom: 20px;
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.login-header h2 {
  margin: 10px 0;
  color: var(--radish-text-primary);
  font-size: var(--radish-font-2xl);
  letter-spacing: -0.01em;
  text-wrap: balance;
}

.login-header p {
  color: var(--radish-text-secondary);
  font-size: var(--radish-font-base);
  line-height: var(--radish-leading-base);
  text-wrap: pretty;
}

.captcha-wrapper {
  display: flex;
  gap: 10px;
  align-items: center;
}

.captcha-img {
  width: 150px;
  height: 40px;
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius-sm);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.captcha-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.captcha-loading {
  color: var(--radish-text-secondary);
  font-size: var(--radish-font-xs);
}

.login-card .remember-item {
  margin-bottom: 4px;
}

.login-btn {
  width: 100%;
  margin-top: 10px;
}

.register-link {
  margin-top: 10px;
  text-align: center;
  font-size: var(--radish-font-base);
  color: var(--radish-text-regular);
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 4px;
}

.source-link {
  margin-top: 16px;
  text-align: center;
  font-size: var(--radish-font-sm);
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
</style>