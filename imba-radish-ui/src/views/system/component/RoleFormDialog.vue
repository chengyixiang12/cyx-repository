<template>
  <el-dialog :title="isAdd ? '新增角色' : '编辑角色'" v-model="visible" width="50vw" :close-on-click-modal="false"
    :before-close="handleClose" class="custom-dialog">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top"
        class="scrollable-form dialog-form-grid">
        <el-form-item label="角色名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入角色名称" />
        </el-form-item>

        <el-form-item label="角色编码" prop="code">
          <el-input v-model="formData.code" placeholder="角色编码ROLE_开头" />
        </el-form-item>

        <el-form-item label="角色状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="默认角色" prop="isDefault">
          <el-switch v-model="formData.isDefault" :active-value="1" :inactive-value="0" active-text="是"
            inactive-text="否" inline-prompt />
        </el-form-item>

        <el-form-item label="固定角色" prop="fixRole">
          <el-switch v-model="formData.fixRole" :active-value="1" :inactive-value="0" active-text="是"
            inactive-text="否" inline-prompt />
        </el-form-item>

        <el-form-item label="排序" prop="sortOrder">
          <el-input v-model="formData.sortOrder" type="number" @input="handleSortInput" placeholder="请填写序号" />
        </el-form-item>

        <el-form-item label="备注" prop="description" class="form-field-full">
          <el-input v-model="formData.description" type="textarea" placeholder="请输入备注" :rows="3" />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitLoading" :disabled="submitLoading" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import { ref, onMounted } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { getRoleApi } from '@/api/role'
import { SysRoleVO } from '@/types/role'

interface FatherParam {
  isAdd?: boolean;
  roleId?: string;
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: any) => Promise<void> | void;
}

const props = withDefaults(defineProps<FatherParam>(), {
  isAdd: false,
  roleId: '',
  onSubmit: undefined,
})

const visible = defineModel<boolean>('visible', { default: false })

const formRef = ref<FormInstance>()
const submitLoading = ref(false)
const formData = ref<SysRoleVO>({
  id: '',
  name: '',
  sortOrder: null,
  code: '',
  description: '',
  status: 1,
  isDefault: 0,
  fixRole: 0,
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入角色编码', trigger: 'blur' }],
  status: [{ required: true, message: '请选择角色状态', trigger: 'blur' }]
}

// 关闭弹窗事件
const handleClose = () => {
  visible.value = false
}

// 提交表单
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

// 获取角色信息（编辑模式）
const getRole = async () => {
  if (!props.isAdd) {
    const res = await getRoleApi(props.roleId)
    formData.value = res
  }
}

// 排序表单输入校验
const handleSortInput = (value: string) => {
  // 替换掉所有非数字的字符，只保留数字
  const numericValue = value.replace(/\D/g, '')
  // 如果有输入，且转成了数字
  if (numericValue) {
    formData.value.sortOrder = parseInt(numericValue, 10)
  } else {
    formData.value.sortOrder = null
  }
}

onMounted(() => {
  getRole()
})
</script>