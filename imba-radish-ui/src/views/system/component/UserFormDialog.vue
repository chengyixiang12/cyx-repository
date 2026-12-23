<template>
  <el-dialog :title="dialogTitle" v-model="dialogVisible" width="50vw" :close-on-click-modal="false"
    @closed="handleClose">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-position="top"
        class="scrollable-form dialog-form-grid">

        <el-form-item label="用户名" prop="username" v-if="isAdd">
          <el-input v-model="formData.username" placeholder="请输入用户名" />
        </el-form-item>

        <el-form-item label="用户名" v-else>
          <el-input v-model="formData.username" disabled />
        </el-form-item>

        <el-form-item label="部门" prop="deptId">
          <el-tree-select v-model="formData.deptId" :data="deptTree" :props="treeProps" check-strictly placeholder="请选择部门"
            clearable filterable :filter-node-method="filterNode" style="width: 100%;" />
        </el-form-item>

        <el-form-item label="密码" prop="password" v-if="isAdd">
          <el-input v-model="formData.password" type="password" placeholder="请输入密码" show-password />
        </el-form-item>

        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="formData.nickname" placeholder="请输入昵称" />
        </el-form-item>

        <el-form-item label="邮箱" prop="email">
          <el-input v-model="formData.email" placeholder="请输入邮箱" />
        </el-form-item>

        <el-form-item label="手机号">
          <el-input v-model="formData.phone" placeholder="请输入手机号" />
        </el-form-item>

        <el-form-item label="角色" :class="{ 'form-field-full': isAdd }">
          <!-- 不用 collapse-tags: 选中的角色直接平铺显示, 输入框够宽就都能看到;
               el-select__selection 是 flex-wrap, 真放不下会自动换行而非折叠成 +N -->
          <el-select v-model="formData.roleIds" multiple placeholder="请选择角色" filterable>
            <el-option v-for="role in roleOptions" :key="role.id" :label="role.name" :value="role.id" />
          </el-select>
        </el-form-item>
      </el-form>

    </div>
    <template #footer>
      <el-button class="btn-cancel" @click="dialogVisible = false">取消</el-button>
      <el-button class="btn-submit" type="primary" :loading="submitLoading" :disabled="submitLoading" @click="handleSubmit">确定</el-button>
    </template>
  </el-dialog>
</template>
<script lang="ts" setup>
import { ref, computed, onMounted } from 'vue'
import { DeptTreeVO } from '@/types/dept'
import { SaveUserDTO } from '@/types/user'
import { getUser } from '@/api/user'
import { getRoleSelectApi } from '@/api/role'
import { GetRoleSelectVO } from '@/types/role'

interface FatherParam {
  isAdd?: boolean;
  deptTree?: DeptTreeVO[];
  userId?: string;
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: any) => Promise<void> | void;
}

const props = withDefaults(defineProps<FatherParam>(), {
  isAdd: false,
  deptTree: () => [],
  userId: '',
  onSubmit: undefined
})

// dialogVisible 对应父组件 v-model:visible
const dialogVisible = defineModel<boolean>('visible', { default: false })

const dialogTitle = computed(() => props.isAdd ? '新增用户' : '编辑用户')

const treeProps = { label: 'name', children: 'children', value: 'id' }

const formRef = ref()
const submitLoading = ref(false)
const formData = ref<SaveUserDTO>({
  username: '',
  password: '',
  nickname: '',
  email: '',
  phone: '',
  deptId: '',
  roleIds: []
})

const formRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  deptId: [{ required: true, message: '请选择部门', trigger: 'blur' }],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

const roleOptions = ref<GetRoleSelectVO[]>([])

const handleClose = () => {
  formRef.value?.resetFields()
}

const handleSubmit = async () => {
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

// 获取用户
const getUserById = async (id: string) => {
  const userInfo = await getUser(id)
  formData.value = {
    username: userInfo.username || '',
    password: '',
    nickname: userInfo.nickname || '',
    email: userInfo.email || '',
    phone: userInfo.phone || '',
    deptId: userInfo.deptId || '',
    roleIds: userInfo.roleIds || []
  }
}

// 加载角色数组
const loadRoles = async () => {
  try {
    const res = await getRoleSelectApi()
    roleOptions.value = res
  } catch (e) {
    console.error('加载角色失败', e)
  }
}

// 部门搜索过滤
const filterNode = (value: string, data: DeptTreeVO) => {
  if (!value) return true
  return data.name.toLowerCase().includes(value.toLowerCase())
}

onMounted(async () => {
  await loadRoles()
  if (props.userId) {
    await getUserById(props.userId)
  }
})
</script>
