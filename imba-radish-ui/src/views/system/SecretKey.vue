<template>
  <ListPage title="密钥管理" :loading="loading" :count="keyList.length" :columns="8" :model="searchForm">
    <template #actions>
      <el-button type="primary" @click="handleOpenGenerateDialog()">生成密钥</el-button>
    </template>

    <template #search>
      <el-form-item label="密钥类型:">
        <el-select v-model="searchForm.type" placeholder="请选择" clearable style="width: 160px">
          <el-option v-for="(label, key) in typeMap" :key="key" :label="label" :value="Number(key)" />
        </el-select>
      </el-form-item>
      <el-form-item label="算法类型:">
        <el-select v-model="searchForm.secretType" placeholder="请选择" clearable style="width: 140px">
          <el-option v-for="opt in SECRET_TYPE_OPTIONS" :key="opt.value" :label="opt.label" :value="opt.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态:">
        <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 110px">
          <el-option v-for="(label, key) in statusMap" :key="key" :label="label" :value="Number(key)" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="keyList" border size="small" style="width: 100%" v-loading="loading && keyList.length > 0"
      height="100%" :row-class-name="tableRowClassName">
        <el-table-column label="序号" min-width="50" align="center">
          <template #default="scope">
            {{ (searchForm.pageNum - 1) * searchForm.pageSize + scope.$index + 1 }}
          </template>
        </el-table-column>
        <el-table-column prop="type" label="密钥类型" align="center" min-width="120">
          <template #default="scope">
            {{ typeMap[String(scope.row.type)] || '未知类型' }}
          </template>
        </el-table-column>
        <el-table-column prop="secretType" label="算法" align="center" min-width="80">
          <template #default="scope">
            <el-tag :type="resolveSecretType(scope.row) === '1' ? 'primary' : 'success'" size="small">
              {{ SECRET_TYPE_MAP[resolveSecretType(scope.row)] || '未知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" align="center" min-width="90">
          <template #default="scope">
            <el-switch :model-value="resolveStatus(scope.row)" :active-value="SECRET_KEY_STATUS.ENABLE"
              :inactive-value="SECRET_KEY_STATUS.DISABLE" active-text="启用" inactive-text="停用" inline-prompt
              @change="(value: number | string | boolean) => changeStatus(scope.row, Number(value))" />
          </template>
        </el-table-column>
        <el-table-column prop="description" label="描述" align="center" show-overflow-tooltip min-width="160" />
        <el-table-column prop="updateBy" label="更新人" align="center" min-width="100" />
        <el-table-column prop="updateTime" label="更新时间" align="center" min-width="160" />
        <el-table-column label="操作" min-width="280" align="center">
          <template #default="scope">
            <div class="action-buttons-container">
              <el-button type="primary" class="action-button" @click="handleReveal(scope.row)">
                获取密钥
              </el-button>
              <el-popconfirm title="确认重新生成该密钥？" confirm-button-text="确认" cancel-button-text="取消"
                @confirm="handleOpenGenerateDialog(scope.row.type)">
                <template #reference>
                  <el-button type="primary" class="action-button">
                    生成
                  </el-button>
                </template>
              </el-popconfirm>
              <el-button type="primary" class="action-button edit-button" @click="handleEdit(scope.row)">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该密钥吗？" width="220" confirm-button-text="确认" cancel-button-text="取消"
                @confirm="handleDelete(scope.row)">
                <template #reference>
                  <el-button type="danger" class="action-button delete-button">
                    删除
                  </el-button>
                </template>
              </el-popconfirm>
            </div>
          </template>
        </el-table-column>
    </el-table>

    <template #footer>
      <el-pagination :current-page="searchForm.pageNum" :page-size="searchForm.pageSize" :total="total"
        :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next, jumper"
        @current-change="handlePageChange" @size-change="handleSizeChange" />
    </template>
  </ListPage>

  <!-- 生成密钥对话框 -->
  <el-dialog v-model="dialogVisible" title="生成密钥" width="480px" :close-on-click-modal="false">
    <el-form ref="formRef" :model="generateForm" :rules="formRules" label-width="100px">
      <el-form-item label="密钥类型" prop="type">
        <el-select v-model="generateForm.type" placeholder="请选择密钥类型" style="width: 100%"
          :disabled="Object.keys(typeMap).length === 0">
          <el-option v-for="(label, key) in typeMap" :key="key" :label="label" :value="Number(key)" />
        </el-select>
      </el-form-item>
      <el-form-item label="算法" prop="secretType">
        <el-radio-group v-model="generateForm.secretType">
          <el-radio v-for="opt in SECRET_TYPE_OPTIONS" :key="opt.value" :value="opt.value">
            {{ opt.label }}
          </el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input v-model="generateForm.description" placeholder="可选：输入描述信息" maxlength="200" show-word-limit />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="generating" @click="handleGenerate">
        确认生成
      </el-button>
    </template>
  </el-dialog>

  <!-- 编辑密钥对话框 -->
  <secret-key-form-dialog v-if="editDialogVisible" v-model:visible="editDialogVisible" :secret-key="editingKey"
    :type-options="typeMap" :on-submit="handleEditSubmit" />

  <!-- 获取密钥对话框（密码校验后展示明文） -->
  <secret-key-reveal-dialog v-if="revealDialogVisible" v-model:visible="revealDialogVisible"
    :secret-key-id="revealKeyId" />
</template>

<script setup lang="ts">
import ListPage from '@/components/layout/ListPage.vue'
import SecretKeyFormDialog from '@/views/system/component/SecretKeyFormDialog.vue'
import SecretKeyRevealDialog from '@/views/system/component/SecretKeyRevealDialog.vue'
import { ref, onMounted, reactive } from 'vue'
import { getSecretKeyListApi, generateKeyApi, updateSecretKeyStatusApi, editSecretKeyApi, deleteSecretKeyApi } from '@/api/secretKey'
import { getDictMapApi } from '@/api/dictData'
import { showMessage } from '@/utils/message'
import type { GetSecretKeyListDTO, SysSecretKeyVO, GenerateKeyDTO, EditSecretKeyDTO } from '@/types/secretKey'
import { SECRET_TYPE_MAP, SECRET_TYPE_OPTIONS, SECRET_KEY_STATUS } from '@/types/secretKey'
import type { FormInstance, FormRules } from 'element-plus'

// 首帧即进入骨架态, 避免空数据先闪出「暂无数据」再切骨架 (骨架条件: loading && count===0)
const loading = ref(true)
const keyList = ref<SysSecretKeyVO[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const generating = ref(false)
const formRef = ref<FormInstance>()

// 编辑弹窗状态
const editDialogVisible = ref(false)
const editingKey = ref<EditSecretKeyDTO>({ id: '', type: 0, description: '' })

// 获取密钥弹窗状态
const revealDialogVisible = ref(false)
const revealKeyId = ref('')

const searchForm = ref<GetSecretKeyListDTO>({
  pageNum: 1,
  pageSize: 10,
  type: null,
  secretType: null,
  status: null
})

// 密钥用途类型字典（value -> label），与后端共用 key_type 字典
const KEY_TYPE_DICT = 'key_type'
const typeMap = ref<Record<string, string>>({})
// 启停状态字典（value -> label），与后端共用 status 字典
const STATUS_DICT = 'status'
const statusMap = ref<Record<string, string>>({})

const generateForm = reactive<GenerateKeyDTO>({
  type: 0,
  secretType: '1'
})

const formRules: FormRules = {
  type: [{ required: true, message: '请选择密钥类型', trigger: 'change' }],
  secretType: [{ required: true, message: '请选择算法', trigger: 'change' }]
}

const loadKeyList = async () => {
  try {
    loading.value = true
    const data = await getSecretKeyListApi(searchForm.value)
    keyList.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

// 兼容历史数据缺少 status 的情况：默认视为启用
const resolveStatus = (row: SysSecretKeyVO): number => {
  return row.status === SECRET_KEY_STATUS.ENABLE || row.status === SECRET_KEY_STATUS.DISABLE
    ? row.status
    : SECRET_KEY_STATUS.ENABLE
}

// 切换启用/停用：成功后重新加载列表（同一用途只允许一个启用密钥，其它行状态可能一并变化）
const changeStatus = async (row: SysSecretKeyVO, status: number) => {
  await updateSecretKeyStatusApi({ id: row.id, status })
  await loadKeyList()
}

// 算法类型：列表明文密钥不再下发，仅按 secretType 回显（历史缺值由 V6 修复脚本补齐）
const resolveSecretType = (row: SysSecretKeyVO): string => {
  return row.secretType === '1' || row.secretType === '2' ? row.secretType : ''
}

// 打开获取密钥弹窗（密码校验通过后才返回密钥明文）
const handleReveal = (row: SysSecretKeyVO) => {
  revealKeyId.value = row.id
  revealDialogVisible.value = true
}

const handleOpenGenerateDialog = (type?: number) => {
  if (typeof type === 'number' && Number.isFinite(type)) {
    // 单行生成：预填该行用途类型
    generateForm.type = type
  } else {
    // 点"生成密钥"按钮：默认选字典第一个类型
    const types = Object.keys(typeMap.value).map(Number)
    generateForm.type = types.length > 0 ? types[0] : 0
  }
  generateForm.secretType = '1' // 默认 RSA
  generateForm.description = ''
  dialogVisible.value = true
}

const handleGenerate = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  try {
    generating.value = true
    await generateKeyApi({
      type: generateForm.type,
      secretType: generateForm.secretType,
      description: generateForm.description || undefined
    })
    dialogVisible.value = false
    await loadKeyList()
  } finally {
    generating.value = false
  }
}

// 打开编辑弹窗
const handleEdit = (row: SysSecretKeyVO) => {
  editingKey.value = { id: row.id, type: row.type, description: row.description ?? '' }
  editDialogVisible.value = true
}

// 提交编辑
const handleEditSubmit = async (formData: EditSecretKeyDTO) => {
  try {
    await editSecretKeyApi(formData)
    editDialogVisible.value = false
    await loadKeyList()
  } catch {
    // 失败时不关闭弹窗
  }
}

// 删除密钥
const handleDelete = async (row: SysSecretKeyVO) => {
  await deleteSecretKeyApi(row.id)
  await loadKeyList()
}

const handlePageChange = (page: number) => {
  searchForm.value.pageNum = page
  loadKeyList()
}

const handleSizeChange = (size: number) => {
  searchForm.value.pageSize = size
  searchForm.value.pageNum = 1
  loadKeyList()
}

// 查询：条件变化后回到第一页
const handleSearch = () => {
  searchForm.value.pageNum = 1
  loadKeyList()
}

// 重置：清空筛选条件并回到第一页
const resetSearch = () => {
  searchForm.value.type = null
  searchForm.value.secretType = null
  searchForm.value.status = null
  searchForm.value.pageNum = 1
  loadKeyList()
}

const tableRowClassName = ({ rowIndex }: { rowIndex: number }) => {
  return rowIndex % 2 === 0 ? 'even-row' : 'odd-row'
}

// 加载密钥用途类型字典（前端下拉与列表回显共用）
const loadTypeDict = async () => {
  try {
    typeMap.value = await getDictMapApi(KEY_TYPE_DICT)
  } catch (error) {
    console.error('加载密钥用途类型字典失败:', error)
    showMessage('密钥用途类型字典加载失败', 'warning')
  }
}

// 加载启停状态字典（搜索下拉）
const loadStatusDict = async () => {
  try {
    statusMap.value = await getDictMapApi(STATUS_DICT)
  } catch (error) {
    console.error('加载状态字典失败:', error)
    showMessage('状态字典加载失败', 'warning')
  }
}

onMounted(async () => {
  await Promise.all([loadTypeDict(), loadStatusDict()])
  loadKeyList()
})
</script>
