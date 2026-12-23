<template>
  <el-dialog :title="isAdd ? '新增部门' : '编辑部门'" v-model="visible" width="50vw" :close-on-click-modal="false"
    :before-close="handleClose">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top"
        class="scrollable-form dialog-form-grid">

        <el-form-item label="父级部门" prop="parentId">
          <el-tree-select v-model="formData.parentId" :data="deptTree" check-strictly placeholder="请选择父级部门" clearable
            filterable :filter-node-method="filterNode" :props="treeProps" style="width: 100%;" />
        </el-form-item>

        <el-form-item label="部门名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入部门名称" />
        </el-form-item>

        <el-form-item label="部门编码" prop="code">
          <el-input v-model="formData.code" placeholder="请输入部门编码" />
        </el-form-item>

        <el-form-item label="排序" prop="osrtOrder">
          <el-input v-model="formData.sortOrder" type="number" @input="handleSortInput" placeholder="请填写序号" />
        </el-form-item>

        <el-form-item label="部门负责人" prop="leaderId" class="form-field-full">
          <el-select v-model="formData.leaderId" placeholder="请选择部门负责人" clearable filterable
            :filter-method="filterUser" :loading="userOptionsLoading" style="width: 100%;">
            <el-option v-for="user in filteredUserOptions" :key="user.id" :label="user.nickname" :value="user.id">
              <div class="user-option">
                <span>{{ user.nickname }}</span>
                <span class="user-option-username">{{ user.username }}</span>
              </div>
            </el-option>
          </el-select>
          <div class="form-tip">流程按部门负责人解析审批人；本部门未设置时沿上级部门向上查找</div>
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
import { getDeptApi, getDeptTreeApi } from '@/api/dept'
import { getUserOptionsApi } from '@/api/user'
import type { UserOptionVO } from '@/types/user'
import { DeptTreeVO, DeptVO } from '@/types/dept'

interface FatherParam {
  isAdd?: boolean;
  deptId?: string | null;
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: any) => Promise<void> | void;
}

const props = withDefaults(defineProps<FatherParam>(), {
  isAdd: false,
  deptId: null,
  onSubmit: undefined,
})
const visible = defineModel<boolean>('visible', { default: false })
const formRef = ref<FormInstance>()
const submitLoading = ref(false)
const formData = ref<DeptVO>({
  id: null,
  name: '',
  sortOrder: null,
  code: '',
  parentId: null,
  leaderId: null,
})
// 部门树数据
const deptTree = ref<any[]>([])
// 负责人候选（启用用户）
const userOptions = ref<UserOptionVO[]>([])
const filteredUserOptions = ref<UserOptionVO[]>([])
const userOptionsLoading = ref(false)
const treeProps = {
  value: 'id',
  label: 'name',
  children: 'children'
}

const rules: FormRules = {
  name: [{ required: true, message: '请输入部门名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入部门编码', trigger: 'blur' }],
  parentId: [{ required: false }],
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

// 获取部门信息（编辑模式）
const getDept = async () => {
  if (!props.isAdd && props.deptId) {
    console.log(props.deptId);
    
    const res = await getDeptApi(props.deptId)
    formData.value = res
  }
}

// 获取父级部门树
const loadDeptTree = async () => {
  try {
    const res = await getDeptTreeApi(props.deptId)
    deptTree.value = res
  } catch (error) {
    console.error('加载部门树失败:', error)
  }
}

// 加载负责人候选；编辑时若原负责人已禁用/删除，补一个占位项避免下拉回显成裸 id
const loadUserOptions = async () => {
  userOptionsLoading.value = true
  try {
    userOptions.value = (await getUserOptionsApi()) || []
    const currentId = formData.value.leaderId
    if (currentId && !userOptions.value.some(user => user.id === currentId)) {
      userOptions.value = [
        ...userOptions.value,
        { id: currentId, username: '已禁用或不存在', nickname: `原负责人（${currentId}）` }
      ]
    }
    filterUser('')
  } catch (error) {
    console.error('加载负责人候选失败:', error)
  } finally {
    userOptionsLoading.value = false
  }
}

// 负责人搜索：昵称与用户名都可匹配
const filterUser = (query: string) => {
  const keyword = query.trim().toLowerCase()
  filteredUserOptions.value = keyword
    ? userOptions.value.filter(user =>
      user.nickname.toLowerCase().includes(keyword) || user.username.toLowerCase().includes(keyword))
    : userOptions.value
}

// 部门搜索过滤
const filterNode = (value: string, data: DeptTreeVO) => {
  if (!value) return true
  return data.name.toLowerCase().includes(value.toLowerCase())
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

onMounted(async () => {
  // 先取详情，保证负责人回显与占位判断基于真实的 leaderId
  await getDept()
  loadDeptTree()
  await loadUserOptions()
})
</script>

<style scoped>
.form-tip {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  line-height: 1.5;
  margin-top: var(--radish-space-1);
}

.user-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--radish-space-4);
}

.user-option-username {
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}
</style>
