<template>
  <ListPage title="流程定义" :loading="loading" :count="list.length" :columns="10" :model="searchForm">
    <template #prefix>
      <el-tooltip placement="bottom" content="wf_process 是业务侧事实源；flow_definition 的版本与发布状态只读投影，不落库">
        <span class="engine-badge">引擎：{{ engineMode }}</span>
      </el-tooltip>
    </template>

    <template #actions>
      <el-button type="primary" @click="handleAdd" class="add-button">新增</el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="编码/名称/说明" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="分类:">
        <el-input v-model="searchForm.category" placeholder="流程分类" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="状态:">
        <el-select v-model="searchForm.status" placeholder="全部" clearable class="status-select">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="list" border size="small" style="width: 100%" height="100%" v-loading="loading"
      highlight-current-row>
      <el-table-column type="index" label="序号" width="60" align="center" />
      <el-table-column prop="processKey" label="流程编码" min-width="150" show-overflow-tooltip />
      <el-table-column prop="processName" label="流程名称" min-width="140" show-overflow-tooltip />
      <el-table-column prop="category" label="分类" min-width="100" show-overflow-tooltip>
        <template #default="{ row }">{{ row.category || '-' }}</template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" width="70" align="center" />
      <el-table-column label="业务状态" width="90" align="center">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="handleToggleStatus(row)" />
        </template>
      </el-table-column>
      <el-table-column label="引擎状态" width="100" align="center">
        <template #default="{ row }">
          <el-tag :type="engineTagType(row)" size="small">{{ engineStatusText(row) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="版本/节点" width="100" align="center">
        <template #default="{ row }">
          {{ row.engineAvailable ? `v${row.engineVersion || '-'} / ${row.engineNodeCount ?? '-'}` : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="运行中" width="80" align="center">
        <template #default="{ row }">{{ row.runningInstanceCount ?? 0 }}</template>
      </el-table-column>
      <el-table-column label="可发起" width="85" align="center">
        <template #default="{ row }">
          <el-tag :type="row.startable ? 'success' : 'info'" size="small">
            {{ row.startable ? '是' : '否' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260" align="center" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons-container">
            <el-button type="primary" size="small" class="action-button" @click="handleEdit(row)">编辑</el-button>
            <el-button type="primary" size="small" class="action-button" :disabled="!row.engineAvailable"
              @click="handlePublish(row)">
              {{ row.enginePublishStatus === 1 ? '重新发布' : '发布' }}
            </el-button>
            <el-dropdown trigger="click" @command="(cmd: string) => handleMore(cmd, row)">
              <el-button type="primary" size="small" class="action-button">更多</el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="export" :disabled="!row.engineAvailable">导出定义 JSON</el-dropdown-item>
                  <el-dropdown-item command="import" :disabled="!row.engineAvailable">导入定义 JSON</el-dropdown-item>
                  <el-dropdown-item command="copy" :disabled="!row.engineAvailable">复制为新版本</el-dropdown-item>
                  <el-dropdown-item command="unpublish" :disabled="!row.engineAvailable || row.enginePublishStatus !== 1">
                    取消发布
                  </el-dropdown-item>
                  <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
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

  <el-dialog v-model="formVisible" :title="isAdd ? '新增流程定义' : '编辑流程定义'" width="50vw"
    :close-on-click-modal="false" destroy-on-close>
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="formRules" label-position="top" class="scrollable-form">
        <el-form-item label="流程编码" prop="processKey">
          <el-input v-model="formData.processKey" :disabled="!isAdd" placeholder="如 purchase-approval，创建后不可修改" />
        </el-form-item>
        <el-form-item label="流程名称" prop="processName">
          <el-input v-model="formData.processName" placeholder="如 采购审批" />
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="formData.category" placeholder="如 行政 / 财务" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="formData.sortOrder" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="业务状态">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="发起表单路径">
          <el-input v-model="formData.formPath" placeholder="预留：自研设计器/业务表单组件路径" />
        </el-form-item>
        <el-form-item label="业务标识">
          <el-radio-group v-model="formData.businessKeyRequired">
            <el-radio value="N">选填</el-radio>
            <el-radio value="Y">必填</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批人策略">
          <el-select v-model="formData.assigneeMode" class="form-select">
            <el-option label="发起时手选（MANUAL）" value="MANUAL" />
            <el-option label="部门负责人（DEPT_LEADER）" value="DEPT_LEADER" />
          </el-select>
        </el-form-item>
        <el-form-item label="发起权限码">
          <el-input v-model="formData.startPermission" placeholder="默认 sys_workflow_start" />
        </el-form-item>
        <el-form-item label="流程说明">
          <el-input v-model="formData.description" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="formData.remark" type="textarea" :rows="2" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item v-if="isAdd" label="默认定义">
          <el-checkbox v-model="formData.createDefaultDefinition">同时创建并发布两级串行默认定义（warm 模式）</el-checkbox>
        </el-form-item>
        <p class="form-tip">编码同时是引擎的 flowCode，已有实例后不可修改。引擎表的版本与发布状态只读展示，请通过「发布」按钮维护。</p>
      </el-form>
    </div>
    <template #footer>
      <el-button @click="formVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>

  <el-dialog v-model="jsonVisible" :title="jsonMode === 'export' ? '导出流程定义 JSON' : '导入流程定义 JSON'"
    width="680px" destroy-on-close>
    <p class="form-tip">
      {{ jsonMode === 'export'
        ? '引擎当前定义的原始 JSON，可用于备份或在其他环境导入。'
        : '粘贴 warm-flow 定义 JSON；flowCode / flowName 会以目录中的值为准。导入只生成新版本草稿，需再点「发布」生效。' }}
    </p>
    <el-input v-model="jsonText" type="textarea" :rows="16" :readonly="jsonMode === 'export'" spellcheck="false" />
    <template #footer>
      <el-button @click="jsonVisible = false">关闭</el-button>
      <el-button v-if="jsonMode === 'export'" type="primary" @click="copyJson">复制</el-button>
      <el-button v-else type="primary" :loading="submitting" @click="submitImport">导入</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import ListPage from '@/components/layout/ListPage.vue'
import {
  getProcessesApi, saveProcessApi, editProcessApi, deleteProcessApi, toggleProcessStatusApi,
  publishProcessApi, unpublishProcessApi, copyProcessApi, exportProcessDefApi, importProcessDefApi
} from '@/api/process'
import type { GetProcessesDTO, WfProcessVO, EditProcessDTO, SaveProcessDTO } from '@/types/process'
import { showMessage } from '@/utils/message'

const loading = ref(false)
const submitting = ref(false)
const list = ref<WfProcessVO[]>([])
const total = ref(0)
const searchForm = ref<GetProcessesDTO>({ pageNum: 1, pageSize: 10, keyword: '', category: null, status: null })

const engineMode = computed(() => {
  if (list.value.length === 0) return '—'
  return list.value[0].engineAvailable ? 'warm-flow' : 'noop（未接入）'
})

const engineStatusText = (row: WfProcessVO) => {
  if (!row.engineAvailable) return '未接入'
  if (row.enginePublishStatus === 1) return '已发布'
  if (row.enginePublishStatus === 9) return '已失效'
  if (row.enginePublishStatus === 0) return '未发布'
  return '无定义'
}

const engineTagType = (row: WfProcessVO) => {
  if (!row.engineAvailable) return 'info'
  if (row.enginePublishStatus === 1) return 'success'
  if (row.enginePublishStatus === 0) return 'warning'
  return 'danger'
}

const loadProcesses = async () => {
  loading.value = true
  try {
    const res = await getProcessesApi({ ...searchForm.value, keyword: searchForm.value.keyword?.trim() || '' })
    list.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error('加载流程目录失败:', error)
  } finally {
    loading.value = false
  }
}

// ---------- 新增 / 编辑 ----------
interface ProcessForm {
  id: string | null
  processKey: string
  processName: string
  category: string
  icon: string
  sortOrder: number
  status: number
  formPath: string
  businessKeyRequired: string
  assigneeMode: string
  startPermission: string
  description: string
  remark: string
  createDefaultDefinition: boolean
}

const emptyForm = (): ProcessForm => ({
  id: null,
  processKey: '',
  processName: '',
  category: '',
  icon: '',
  sortOrder: 0,
  status: 1,
  formPath: '',
  businessKeyRequired: 'N',
  assigneeMode: 'MANUAL',
  startPermission: 'sys_workflow_start',
  description: '',
  remark: '',
  createDefaultDefinition: true
})

const formVisible = ref(false)
const isAdd = ref(true)
const formRef = ref<FormInstance>()
const formData = ref<ProcessForm>(emptyForm())
const formRules: FormRules = {
  processKey: [
    { required: true, message: '请输入流程编码', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_-]+$/, message: '只能包含字母、数字、下划线和短横线', trigger: 'blur' }
  ],
  processName: [{ required: true, message: '请输入流程名称', trigger: 'blur' }]
}

const handleAdd = () => {
  isAdd.value = true
  formData.value = emptyForm()
  formVisible.value = true
}

const handleEdit = (row: WfProcessVO) => {
  isAdd.value = false
  formData.value = {
    id: row.id,
    processKey: row.processKey,
    processName: row.processName,
    category: row.category || '',
    icon: row.icon || '',
    sortOrder: row.sortOrder ?? 0,
    status: row.status ?? 1,
    formPath: row.formPath || '',
    businessKeyRequired: row.businessKeyRequired || 'N',
    assigneeMode: row.assigneeMode || 'MANUAL',
    startPermission: row.startPermission || 'sys_workflow_start',
    description: row.description || '',
    remark: row.remark || '',
    createDefaultDefinition: false
  }
  formVisible.value = true
}

const submitForm = async () => {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (isAdd.value) {
      const payload: SaveProcessDTO = {
        processKey: formData.value.processKey.trim(),
        processName: formData.value.processName.trim(),
        category: formData.value.category || null,
        icon: formData.value.icon || null,
        sortOrder: formData.value.sortOrder,
        status: formData.value.status,
        formPath: formData.value.formPath || null,
        businessKeyRequired: formData.value.businessKeyRequired,
        assigneeMode: formData.value.assigneeMode,
        startPermission: formData.value.startPermission || null,
        description: formData.value.description || null,
        remark: formData.value.remark || null,
        createDefaultDefinition: formData.value.createDefaultDefinition
      }
      await saveProcessApi(payload)
      showMessage('新增成功', 'success')
    } else {
      const payload: EditProcessDTO = {
        id: formData.value.id as string,
        processName: formData.value.processName.trim(),
        category: formData.value.category || null,
        icon: formData.value.icon || null,
        sortOrder: formData.value.sortOrder,
        status: formData.value.status,
        formPath: formData.value.formPath || null,
        businessKeyRequired: formData.value.businessKeyRequired,
        assigneeMode: formData.value.assigneeMode,
        startPermission: formData.value.startPermission || null,
        description: formData.value.description || null,
        remark: formData.value.remark || null
      }
      await editProcessApi(payload)
      showMessage('修改成功', 'success')
    }
    formVisible.value = false
    await loadProcesses()
  } catch (error) {
    console.error('保存流程定义失败:', error)
  } finally {
    submitting.value = false
  }
}

// ---------- 行操作 ----------
const handleToggleStatus = async (row: WfProcessVO) => {
  const next = row.status === 1 ? 0 : 1
  try {
    await toggleProcessStatusApi(row.id, next)
    showMessage(next === 1 ? '已启用' : '已停用', 'success')
    await loadProcesses()
  } catch (error) {
    console.error('切换状态失败:', error)
  }
}

const handlePublish = async (row: WfProcessVO) => {
  try {
    await ElMessageBox.confirm(
      `发布「${row.processName}」的最新版本定义？旧版本会被置为失效，运行中实例不受影响。`,
      '发布确认', { type: 'warning' }
    )
  } catch { return }
  try {
    await publishProcessApi(row.processKey)
    showMessage('发布成功', 'success')
    await loadProcesses()
  } catch (error) {
    console.error('发布失败:', error)
  }
}

const handleMore = async (command: string, row: WfProcessVO) => {
  switch (command) {
    case 'export': await openExport(row); break
    case 'import': openImport(row); break
    case 'copy': await handleSimpleAction('复制', row, () => copyProcessApi(row.processKey)); break
    case 'unpublish': await handleSimpleAction('取消发布', row, () => unpublishProcessApi(row.processKey)); break
    case 'delete': await handleDelete(row); break
  }
}

const handleSimpleAction = async (label: string, row: WfProcessVO, action: () => Promise<unknown>) => {
  try {
    await ElMessageBox.confirm(`确认${label}流程「${row.processName}」对应的引擎定义？`, `${label}确认`, { type: 'warning' })
  } catch { return }
  try {
    await action()
    showMessage(`${label}成功`, 'success')
    await loadProcesses()
  } catch (error) {
    console.error(`${label}失败:`, error)
  }
}

const handleDelete = async (row: WfProcessVO) => {
  try {
    await ElMessageBox.confirm(
      `确认删除流程「${row.processName}」？仅删除业务目录行，引擎定义与版本链会保留。`,
      '删除确认', { type: 'warning' }
    )
  } catch { return }
  try {
    await deleteProcessApi(row.id)
    showMessage('删除成功', 'success')
    await loadProcesses()
  } catch (error) {
    console.error('删除失败:', error)
  }
}

// ---------- 定义 JSON ----------
const jsonVisible = ref(false)
const jsonMode = ref<'export' | 'import'>('export')
const jsonText = ref('')
const jsonProcessKey = ref('')

const openExport = async (row: WfProcessVO) => {
  try {
    const raw = await exportProcessDefApi(row.processKey)
    try { jsonText.value = JSON.stringify(JSON.parse(raw), null, 2) } catch { jsonText.value = raw }
    jsonMode.value = 'export'
    jsonVisible.value = true
  } catch (error) {
    console.error('导出定义失败:', error)
  }
}

const openImport = (row: WfProcessVO) => {
  jsonProcessKey.value = row.processKey
  jsonText.value = ''
  jsonMode.value = 'import'
  jsonVisible.value = true
}

const submitImport = async () => {
  if (!jsonText.value.trim()) {
    showMessage('请粘贴流程定义 JSON', 'warning')
    return
  }
  submitting.value = true
  try {
    await importProcessDefApi({ processKey: jsonProcessKey.value, definitionJson: jsonText.value.trim() })
    showMessage('导入成功，请点击「发布」使新版本生效', 'success')
    jsonVisible.value = false
    await loadProcesses()
  } catch (error) {
    console.error('导入定义失败:', error)
  } finally {
    submitting.value = false
  }
}

const copyJson = async () => {
  try {
    await navigator.clipboard.writeText(jsonText.value)
    showMessage('已复制到剪贴板', 'success')
  } catch {
    showMessage('复制失败，请手动选择文本', 'warning')
  }
}

// ---------- 搜索与分页 ----------
const handleSearch = () => {
  searchForm.value.pageNum = 1
  loadProcesses()
}

const resetSearch = () => {
  searchForm.value.keyword = ''
  searchForm.value.category = null
  searchForm.value.status = null
  searchForm.value.pageNum = 1
  loadProcesses()
}

const handlePageChange = (page: number) => {
  searchForm.value.pageNum = page
  loadProcesses()
}

const handleSizeChange = (size: number) => {
  searchForm.value.pageSize = size
  searchForm.value.pageNum = 1
  loadProcesses()
}

onMounted(() => {
  loadProcesses()
})
</script>

<style scoped>
.engine-badge {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  cursor: help;
}

.form-tip {
  margin: var(--radish-space-1) 0 0;
  font-size: var(--radish-font-xs);
  line-height: 1.6;
  color: var(--radish-text-secondary);
}

.form-select,
.keyword-input,
.status-select {
  width: 100%;
}
</style>
