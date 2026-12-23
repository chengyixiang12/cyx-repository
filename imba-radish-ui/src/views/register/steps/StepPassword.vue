<template>
  <el-form :model="formData" :rules="rules" ref="formRef">
    <el-form-item prop="password">
      <el-input type="password" v-model="formData.password" placeholder="请输入密码（6-20位）" prefix-icon="Lock"
        size="large" show-password />
    </el-form-item>
    <el-form-item prop="confirmPassword">
      <el-input type="password" v-model="formData.confirmPassword" placeholder="请再次输入密码" prefix-icon="Lock"
        size="large" show-password />
    </el-form-item>
    <el-form-item>
      <div class="btn-group">
        <el-button size="large" round class="btn-half" @click="emit('prev')">上一步</el-button>
        <el-button type="primary" size="large" round class="btn-half" @click="handleNext">下一步</el-button>
      </div>
    </el-form-item>
  </el-form>
</template>

<script lang="ts" setup>
import type { RegisterDTO } from '@/types/register'
import type { FormInstance, FormRules } from 'element-plus'
import { ref } from 'vue'

const formData = defineModel<RegisterDTO>({ required: true })
const emit = defineEmits<{
  (e: 'prev'): void
  (e: 'next'): void
}>()

const formRef = ref<FormInstance>()

const validateConfirmPassword = (rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请确认密码'))
  } else if (value !== formData.value.password) {
    callback(new Error('两次输入密码不一致'))
  } else {
    callback()
  }
}

const rules: FormRules = {
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度在6到20个字符之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: validateConfirmPassword, trigger: 'blur' }
  ]
}

const handleNext = async () => {
  try {
    const valid = await formRef.value?.validate()
    if (valid) {
      emit('next')
    }
  } catch {
    // 校验失败时不执行下一步
  }
}
</script>

<style scoped>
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
