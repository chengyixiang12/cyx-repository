<template>
    <el-dialog :title="isAdd ? '新增字典类型' : '编辑字典类型'" v-model="visible" width="50vw" :close-on-click-modal="false"
        :before-close="handleClose">
        <div class="dialog-body-wrapper">
            <el-form ref="formRef" :model="formData" :rules="rules" label-position="top"
                class="scrollable-form dialog-form-grid">
                <el-form-item label="字典名称" prop="dictName">
                    <el-input v-model="formData.dictName" placeholder="请输入字典名称" />
                </el-form-item>
                <el-form-item :disabled="!props.isAdd" label="字典类型" prop="dictType">
                    <el-input v-model="formData.dictType" placeholder="请输入字典类型" />
                </el-form-item>
                <el-form-item label="状态" prop="status">
                    <el-radio-group v-model="formData.status">
                        <el-radio :value="1">启用</el-radio>
                        <el-radio :value="0">禁用</el-radio>
                    </el-radio-group>
                </el-form-item>
                <el-form-item label="排序" prop="sortOrder">
                    <el-input v-model="formData.sortOrder" type="number" @input="handleSortInput" placeholder="请输入排序值（数字越小越靠前）" />
                </el-form-item>
                <el-form-item label="备注" prop="remark" class="form-field-full">
                    <el-input v-model="formData.remark" type="textarea" :rows="3" placeholder="请输入备注" />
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
import { getDictTypeApi } from '@/api/dictType'
import type { SaveDictTypeDTO } from '@/types/dictType'

interface FatherParam {
    isAdd?: boolean
    dictTypeId?: string
    /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
    onSubmit?: (data: any) => Promise<void> | void
}

const props = withDefaults(defineProps<FatherParam>(), {
    isAdd: false,
    dictTypeId: '',
    onSubmit: undefined
})

const visible = defineModel<boolean>('visible', { default: false })

const formRef = ref<FormInstance>()
const submitLoading = ref(false)

const formData = ref<SaveDictTypeDTO>({
    dictName: '',
    dictType: '',
    status: 1,
    sortOrder: null,
    remark: ''
})

const rules: FormRules = {
    dictName: [{ required: true, message: '请输入字典名称', trigger: 'blur' }],
    dictType: [{ required: true, message: '请输入字典类型', trigger: 'blur' }],
    status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const handleClose = () => {
    visible.value = false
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

const loadDictType = async () => {
    if (!props.isAdd && props.dictTypeId) {
        const res = await getDictTypeApi(props.dictTypeId)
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
    loadDictType()
})
</script>