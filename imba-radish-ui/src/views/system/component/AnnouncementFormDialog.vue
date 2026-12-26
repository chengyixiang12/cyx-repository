<template>
    <el-dialog :title="isAdd ? '新增公告' : '编辑公告'" v-model="visible" width="50vw" :close-on-click-modal="false">
        <el-form ref="formRef" :model="formData" :rules="rules" label-position="top" class="scrollable-form">
            <el-form-item label="公告标题" prop="title">
                <el-input v-model="formData.title" maxlength="255" show-word-limit placeholder="请输入公告标题" />
            </el-form-item>
            <el-form-item label="公告内容" prop="context">
                <el-input v-model="formData.context" type="textarea" :rows="5" maxlength="1000" show-word-limit
                    placeholder="请输入公告内容" />
            </el-form-item>
            <el-form-item label="公布时间" prop="publishTime">
                <el-date-picker v-model="formData.publishTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss"
                    placeholder="选择公布时间" style="width: 100%" />
            </el-form-item>
            <el-form-item label="状态" prop="status">
                <el-radio-group v-model="formData.status">
                    <el-radio :value="ANNOUNCEMENT_STATUS.PUBLISHED">发布</el-radio>
                    <el-radio :value="ANNOUNCEMENT_STATUS.DRAFT">草稿</el-radio>
                </el-radio-group>
            </el-form-item>
            <el-form-item label="排序" prop="sortOrder">
                <el-input v-model="formData.sortOrder" type="number" placeholder="数字越小越靠前" />
            </el-form-item>
        </el-form>

        <template #footer>
            <el-button @click="visible = false">取消</el-button>
            <el-button type="primary" :loading="submitLoading" :disabled="submitLoading" @click="submitForm">确定</el-button>
        </template>
    </el-dialog>
</template>

<script lang="ts" setup>
import { ref, onMounted } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { getAnnouncementApi } from '@/api/announcement'
import { ANNOUNCEMENT_STATUS, type SaveAnnouncementDTO } from '@/types/announcement'

interface FatherParam {
    isAdd?: boolean
    announcementId?: string
    /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
    onSubmit?: (data: SaveAnnouncementDTO) => Promise<void> | void
}

const props = withDefaults(defineProps<FatherParam>(), {
    isAdd: false,
    announcementId: '',
    onSubmit: undefined
})

const visible = defineModel<boolean>('visible', { default: false })
const formRef = ref<FormInstance>()
const submitLoading = ref(false)

const formatNow = () => {
    const now = new Date()
    const pad = (value: number) => String(value).padStart(2, '0')
    return `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`
}

const formData = ref<SaveAnnouncementDTO>({
    title: '',
    context: '',
    publishTime: formatNow(),
    status: ANNOUNCEMENT_STATUS.PUBLISHED,
    sortOrder: null
})

const rules: FormRules = {
    title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
    context: [{ required: true, message: '请输入公告内容', trigger: 'blur' }],
    publishTime: [{ required: true, message: '请选择公布时间', trigger: 'change' }],
    status: [{ required: true, message: '请选择状态', trigger: 'change' }]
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

const loadAnnouncement = async () => {
    if (props.isAdd || !props.announcementId) return
    const res = await getAnnouncementApi(props.announcementId)
    formData.value = {
        title: res.title,
        context: res.context,
        publishTime: res.publishTime,
        status: res.status,
        sortOrder: res.sortOrder
    }
}

onMounted(() => {
    loadAnnouncement()
})
</script>
