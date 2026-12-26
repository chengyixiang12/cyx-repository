<template>
  <el-form :model="formData" :rules="rules" ref="formRef">
    <el-form-item prop="verificationCode">
      <div class="captcha-wrapper">
        <el-input v-model="formData.verificationCode" placeholder="请输入邮箱验证码" prefix-icon="Key" size="large"
          maxlength="6" class="captcha-input" />
        <el-button class="send-btn" size="large" @click="sendCode" :disabled="countdown > 0">
          {{ countdown > 0 ? `${countdown}s 后重试` : '发送验证码' }}
        </el-button>
      </div>
    </el-form-item>
    <el-form-item>
      <div class="btn-group">
        <el-button size="large" round class="btn-half" @click="emit('prev')">上一步</el-button>
        <el-button type="primary" size="large" round class="btn-half" :loading="submitting"
          @click="complete">完成注册</el-button>
      </div>
    </el-form-item>
  </el-form>
</template>

<script lang="ts" setup>
import type { RegisterDTO } from '@/types/register'
import { ref, onUnmounted } from 'vue'
import { registerApi, sendRegistCaptchaApi } from '@/api/register'
import type { FormInstance, FormRules } from 'element-plus'
import { RSAUtil } from '@/utils/rsa'
import { getPublicKeyApi } from '@/api/auth'

const formData = defineModel<RegisterDTO>({ required: true })
const emit = defineEmits<{
  (e: 'prev'): void
  (e: 'next'): void
}>()

const formRef = ref<FormInstance>()
const submitting = ref(false)
const countdown = ref(0)
let timer: number | null = null

const rules: FormRules = {
  verificationCode: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
    { min: 6, max: 6, message: '验证码为6位数字', trigger: 'blur' }
  ]
}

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

const sendCode = async () => {
  try {
    await sendRegistCaptchaApi(formData.value.email)
    startCountdown()
  } catch (error) {
    console.error('发送验证码失败:', error)
  }
}

const complete = async () => {
  try {
    const valid = await formRef.value?.validate()
    if (!valid) return
    submitting.value = true
    const publicKey = await getPublicKeyApi()
    // 对副本加密并提交，不覆盖 formData.password：注册失败重试时仍使用明文密码，
    // 否则密文会被二次加密，超出 RSA-OAEP 可加密长度上限
    const payload: RegisterDTO = {
      ...formData.value,
      password: RSAUtil.encrypt(formData.value.password, publicKey)
    }
    await registerApi(payload)
    emit('next')
  } catch (error) {
    // 后端返回的 msg 已由响应拦截器统一提示，这里不再二次提示
    console.error('注册失败:', error)
  } finally {
    submitting.value = false
  }
}

// 卸载页面时，清理定时器
onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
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

.btn-group {
  display: flex;
  gap: var(--radish-space-3);
  width: 100%;
  margin-top: 6px;
}

.btn-half {
  flex: 1;
}
</style>
