<template>
<el-dialog title="重命名" v-model="visible" width="50vw" :close-on-click-modal="false"
    :before-close="handleClose">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" label-position="top"
        class="scrollable-form">
        <el-form-item label="标题" prop="title">
          <el-input v-model="formData.title" placeholder="请输入标题" />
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
import type { FormInstance } from 'element-plus'
import { getTitleApi } from '@/api/dialogueHistory'
import { GetTitleVO } from '@/types/dialogueHistory';

const formRef = ref<FormInstance>();
const submitLoading = ref(false);
const formData = ref<GetTitleVO>({
    id: null,
    title: null
});

interface FatherParam {
  dialogId?: string | null;
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: any) => Promise<void> | void;
}

const props = withDefaults(defineProps<FatherParam>(), {
  dialogId: null,
  onSubmit: undefined
})

const visible = defineModel<boolean>('visible', { default: false })

// 获取标题
const getTitle = async () => {
    const res = await getTitleApi(props.dialogId);
    formData.value = res;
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

onMounted(() => {
    getTitle();
})

</script>
<style scoped>
.dialog-body-wrapper {
  flex: 1;
  overflow-y: auto;
  max-height: 60vh;
  padding-right: 10px;
}

.dialog-body-wrapper::-webkit-scrollbar {
  height: 6px;
  width: 5px;
}
.dialog-body-wrapper::-webkit-scrollbar-thumb {
  background-color: rgba(0, 0, 0, 0.2);
  border-radius: var(--radish-radius-sm);
}

/* 表单间距与 padding 已收敛到 theme.css 的全局 .scrollable-form, 此处不再重复 */</style>