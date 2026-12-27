<template>
  <el-dialog title="获取密钥" v-model="visible" width="560px" :close-on-click-modal="false"
    @closed="handleClosed">
    <!-- 第一步：校验当前登录密码 -->
    <template v-if="!detail">
      <el-alert type="warning" :closable="false" show-icon class="reveal-tip"
        title="密钥为敏感信息，需验证当前登录账号的密码后才能查看" />
      <el-form ref="formRef" :model="formData" :rules="rules" label-width="80px" @submit.prevent>
        <el-form-item label="登录密码" prop="password">
          <el-input v-model="formData.password" type="password" show-password placeholder="请输入当前登录密码"
            autocomplete="off" @keyup.enter="handleVerify" />
        </el-form-item>
      </el-form>
    </template>

    <!-- 第二步：展示密钥明文 -->
    <template v-else>
      <el-alert type="success" :closable="false" show-icon class="reveal-tip"
        title="密码校验通过，关闭弹窗后密钥不再显示，请妥善保管" />
      <div v-if="isRsa" class="key-block">
        <div class="key-block__header">
          <span class="key-block__label">公钥（RSA）</span>
          <el-button type="primary" link @click="copyText(detail.publicKey || '', '公钥')">复制</el-button>
        </div>
        <el-input :model-value="detail.publicKey || ''" type="textarea" :rows="4" readonly resize="none"
          class="key-block__value" />
      </div>
      <div v-if="isRsa" class="key-block">
        <div class="key-block__header">
          <span class="key-block__label">私钥（RSA）</span>
          <el-button type="primary" link @click="copyText(detail.privateKey || '', '私钥')">复制</el-button>
        </div>
        <el-input :model-value="detail.privateKey || ''" type="textarea" :rows="6" readonly resize="none"
          class="key-block__value" />
      </div>
      <div v-else class="key-block">
        <div class="key-block__header">
          <span class="key-block__label">密钥（AES 对称密钥）</span>
          <el-button type="primary" link @click="copyText(detail.privateKey || '', '密钥')">复制</el-button>
        </div>
        <el-input :model-value="detail.privateKey || ''" type="textarea" :rows="3" readonly resize="none"
          class="key-block__value" />
      </div>
    </template>

    <template #footer>
      <template v-if="!detail">
        <el-button @click="visible = false">取消</el-button>
        <el-button type="primary" :loading="verifying" :disabled="verifying" @click="handleVerify">验证并查看</el-button>
      </template>
      <el-button v-else type="primary" @click="visible = false">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import { computed, ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { getPublicKeyApi } from '@/api/auth'
import { getSecretKeyDetailApi } from '@/api/secretKey'
import { RSAUtil } from '@/utils/rsa'
import { showMessage } from '@/utils/message'
import type { SecretKeyDetailVO } from '@/types/secretKey'

interface FatherParam {
  /** 要获取密钥的行主键 */
  secretKeyId: string
}

const props = defineProps<FatherParam>()
const visible = defineModel<boolean>('visible', { default: false })
const formRef = ref<FormInstance>()
const verifying = ref(false)
const detail = ref<SecretKeyDetailVO | null>(null)

const formData = ref({ password: '' })

const rules: FormRules = {
  password: [{ required: true, message: '请输入登录密码', trigger: 'blur' }]
}

const isRsa = computed(() => detail.value?.secretType === '1')

const handleVerify = async () => {
  if (verifying.value) return
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  verifying.value = true
  try {
    const publicKey = await getPublicKeyApi()
    const encrypted = RSAUtil.encrypt(formData.value.password, publicKey)
    detail.value = await getSecretKeyDetailApi({ id: props.secretKeyId, password: encrypted })
    formData.value.password = ''
  } catch {
    // 密码错误等提示由响应拦截器统一展示，此处停留在密码输入步骤
    formData.value.password = ''
  } finally {
    verifying.value = false
  }
}

const copyText = async (text: string, label: string) => {
  if (!text) return
  try {
    await navigator.clipboard.writeText(text)
    showMessage(`${label}已复制`, 'success')
  } catch {
    showMessage('复制失败，请手动选择文本复制', 'warning')
  }
}

// 关闭后清空明文，避免再次打开时残留
const handleClosed = () => {
  detail.value = null
  formData.value.password = ''
  formRef.value?.clearValidate()
}
</script>

<style scoped>
.reveal-tip {
  margin-bottom: var(--radish-space-3);
}

.key-block {
  margin-bottom: var(--radish-space-3);
}

.key-block:last-child {
  margin-bottom: 0;
}

.key-block__header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.key-block__label {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.key-block__value :deep(textarea) {
  font-family: monospace;
  font-size: var(--radish-font-xs);
  word-break: break-all;
}
</style>
