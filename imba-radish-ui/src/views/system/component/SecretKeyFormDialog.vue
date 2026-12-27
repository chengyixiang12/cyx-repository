<template>
  <el-dialog title="编辑密钥" v-model="visible" width="480px" :close-on-click-modal="false">
    <el-form ref="formRef" :model="formData" :rules="rules" label-width="100px">
      <el-form-item label="密钥类型" prop="type">
        <el-select v-model="formData.type" placeholder="请选择密钥类型" style="width: 100%">
          <el-option v-for="(label, key) in typeOptions" :key="key" :label="label" :value="Number(key)" />
        </el-select>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="formData.description" placeholder="可选：输入描述信息" maxlength="200" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitLoading" :disabled="submitLoading" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import { ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { EditSecretKeyDTO } from '@/types/secretKey'

interface FatherParam {
  /** 待编辑的密钥行数据（弹窗用 v-if 控制，每次打开重新初始化） */
  secretKey: EditSecretKeyDTO
  /** 密钥用途类型字典：value -> label */
  typeOptions: Record<string, string>
  /** 提交处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: EditSecretKeyDTO) => Promise<void> | void
}

const props = defineProps<FatherParam>()
const visible = defineModel<boolean>('visible', { default: false })
const formRef = ref<FormInstance>()
const submitLoading = ref(false)

const formData = ref<EditSecretKeyDTO>({
  id: props.secretKey.id,
  type: props.secretKey.type,
  description: props.secretKey.description ?? ''
})

const rules: FormRules = {
  type: [{ required: true, message: '请选择密钥类型', trigger: 'change' }]
}

const submitForm = async () => {
  if (submitLoading.value) return
  submitLoading.value = true
  try {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return
    await props.onSubmit?.(formData.value)
  } finally {
    submitLoading.value = false
  }
}
</script>
