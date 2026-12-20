<template>
  <ListPage title="行政区划" :loading="searchActive ? loading : treeLoading" :count="searchActive ? total : treeData.length"
    :columns="8" :model="searchForm">
    <template #actions>
      <el-button type="primary" class="add-button" @click="handleAdd">新增</el-button>
      <el-button type="primary" class="export-button" @click="openImportDialog">导入</el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="区划名称/编码/简称" clearable class="keyword-input"
          @keyup.enter="handleSearch" />
      </el-form-item>
      <el-form-item label="层级:">
        <el-select v-model="searchForm.level" placeholder="全部层级" clearable style="width: 130px">
          <el-option v-for="item in LEVEL_OPTIONS" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态:">
        <el-select v-model="searchForm.status" placeholder="全部" clearable style="width: 100px">
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <!-- 树形浏览：懒加载逐级展开 -->
    <el-table v-if="!searchActive" :key="treeKey" :data="treeData" border size="small" style="width: 100%"
      v-loading="treeLoading" row-key="id" lazy :load="loadNode"
      :tree-props="{ children: 'children', hasChildren: 'hasChildren' }" height="100%">
      <el-table-column prop="name" label="区划名称" show-overflow-tooltip min-width="220" />
      <el-table-column prop="code" label="区划编码" show-overflow-tooltip min-width="120" align="center" />
      <el-table-column label="层级" min-width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="levelTagType(row.level)">{{ formatLevel(row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="简称" min-width="100" align="center" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.shortName || '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="sortOrder" label="排序" min-width="70" align="center" />
      <el-table-column label="状态" min-width="80" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 0 ? 'info' : 'success'">
            {{ row.status === 0 ? '停用' : '启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="updateTime" label="更新时间" min-width="160" align="center" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.updateTime || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="220" align="center" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons-container">
            <el-button type="primary" class="action-button" :disabled="row.level >= 5" @click="handleAddChild(row)">
              新增下级
            </el-button>
            <el-button type="primary" class="action-button" @click="handleEdit(row)">编辑</el-button>
            <el-button type="danger" class="action-button" @click="handleDeleteClick(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <!-- 搜索模式：服务端分页平铺 -->
    <el-table v-else :data="pagedList" border size="small" style="width: 100%" v-loading="loading" height="100%">
      <el-table-column label="序号" min-width="60" align="center" type="index" />
      <el-table-column prop="name" label="区划名称" show-overflow-tooltip min-width="180" />
      <el-table-column prop="code" label="区划编码" show-overflow-tooltip min-width="120" align="center" />
      <el-table-column label="层级" min-width="100" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="levelTagType(row.level)">{{ formatLevel(row.level) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="上级区划" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.parentName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="状态" min-width="80" align="center">
        <template #default="{ row }">
          <el-tag size="small" :type="row.status === 0 ? 'info' : 'success'">
            {{ row.status === 0 ? '停用' : '启用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="150" align="center" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons-container">
            <el-button type="primary" class="action-button" @click="handleEdit(row)">编辑</el-button>
            <el-button type="danger" class="action-button" @click="handleDeleteClick(row)">删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <template #footer>
      <template v-if="!searchActive">
        <span class="region-tip">当前显示 {{ treeData.length }} 个顶级区划 · 点击名称前的箭头逐级展开下级，数据按需加载</span>
      </template>
      <el-pagination v-else :current-page="searchForm.pageNum" :page-size="searchForm.pageSize" :total="total"
        :page-sizes="[10, 20, 50, 100]" layout="total, sizes, prev, pager, next, jumper"
        @current-change="handlePageChange" @size-change="handleSizeChange" />
    </template>
  </ListPage>

  <!-- 新增 / 编辑弹窗 -->
  <region-form-dialog v-if="formVisible" v-model:visible="formVisible" :is-add="formIsAdd" :region-id="formRegionId"
    :default-parent-id="formDefaultParentId" :default-parent-name="formDefaultParentName" :on-submit="handleFormSubmit" />

  <!-- 导入弹窗 -->
  <el-dialog v-model="importVisible" title="导入行政区划" width="640px" :close-on-click-modal="false"
    :before-close="handleImportClose">
    <div class="import-tips">
      <p>1. 支持 JSON 数组：<code>[{"code":"110000","name":"北京市","parentCode":null}]</code>，也可直接导入带 <code>children</code> 的省市区嵌套树。</p>
      <p>2. 编码为 6 位（省/市/县）、9 位（乡镇街道）、12 位（村社区）；未提供 parentCode 时按编码规则自动推断上级。</p>
      <p>3. 按编码 upsert：已存在的编码更新信息，不存在的编码新增；请按 省 → 市 → 区县 → 乡镇 → 村 的顺序准备数据。</p>
    </div>
    <el-upload drag :auto-upload="false" :limit="1" accept=".json,application/json" :file-list="importFileList"
      :on-change="handleImportFileChange" :on-remove="handleImportFileRemove" :on-exceed="handleImportExceed">
      <el-icon class="el-icon--upload">
        <UploadFilled />
      </el-icon>
      <div class="el-upload__text">将 JSON 文件拖到此处，或 <em>点击选择文件</em></div>
      <template #tip>
        <div class="el-upload__tip">单文件建议不超过 50MB，前端会自动分片批量提交</div>
      </template>
    </el-upload>
    <div v-if="importProgress.total > 0" class="import-progress">
      <el-progress :percentage="importPercent" :status="importStatus" />
      <div class="import-count">已处理 {{ importProgress.done }} / {{ importProgress.total }} 条</div>
    </div>
    <div v-if="importResult" class="import-result">
      <div class="import-result-summary">
        本次导入：新增 <strong>{{ importResult.inserted }}</strong> 条，更新
        <strong>{{ importResult.updated }}</strong> 条，失败 <strong>{{ importResult.failed }}</strong> 条
      </div>
      <ul v-if="importResult.errors?.length" class="import-errors">
        <li v-for="(err, idx) in importResult.errors" :key="idx">{{ err }}</li>
      </ul>
    </div>
    <template #footer>
      <el-button :disabled="importing" @click="handleImportClose">关闭</el-button>
      <el-button type="primary" :loading="importing" :disabled="!importFileName" @click="handleImport">开始导入</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { UploadFile } from 'element-plus'
import RegionFormDialog from './component/RegionFormDialog.vue'
import {
  getRegionChildrenApi,
  getRegionsApi,
  deleteRegionApi,
  saveRegionApi,
  updateRegionApi,
  importRegionsApi
} from '@/api/region'
import type { RegionTreeVO, RegionVO, ImportRegionItem, RegionFormModel } from '@/types/region'

const LEVEL_OPTIONS = [
  { value: 1, label: '1 级 · 省级' },
  { value: 2, label: '2 级 · 地级' },
  { value: 3, label: '3 级 · 县级' },
  { value: 4, label: '4 级 · 乡镇街道' },
  { value: 5, label: '5 级 · 村社区' },
]

const formatLevel = (level?: number) => {
  const map: Record<number, string> = { 1: '省级', 2: '地级', 3: '县级', 4: '乡镇街道', 5: '村社区' }
  return map[level ?? 0] ?? `${level}级`
}

const levelTagType = (level?: number): 'primary' | 'success' | 'warning' | 'info' | 'danger' => {
  const map: Record<number, 'primary' | 'success' | 'warning' | 'info' | 'danger'> = {
    1: 'danger', 2: 'warning', 3: 'primary', 4: 'success', 5: 'info'
  }
  return map[level ?? 0] ?? 'info'
}

/* ------------------------------ 搜索 ------------------------------ */
const searchForm = ref({
  keyword: '',
  level: null as number | null,
  status: null as number | null,
  pageNum: 1,
  pageSize: 20
})
const searchActive = ref(false)
const loading = ref(false)
const pagedList = ref<RegionVO[]>([])
const total = ref(0)

const loadPaged = async () => {
  loading.value = true
  try {
    const data = await getRegionsApi({
      keyword: searchForm.value.keyword.trim(),
      level: searchForm.value.level,
      status: searchForm.value.status,
      pageNum: searchForm.value.pageNum,
      pageSize: searchForm.value.pageSize
    })
    pagedList.value = data?.records || []
    total.value = Number(data?.total || 0)
  } catch (error) {
    console.error('查询行政区划失败:', error)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  const { keyword, level, status } = searchForm.value
  if (!keyword.trim() && level === null && status === null) {
    // 无过滤条件时回到树形浏览
    searchActive.value = false
    reloadTree()
    return
  }
  searchActive.value = true
  searchForm.value.pageNum = 1
  loadPaged()
}

const resetSearch = () => {
  searchForm.value.keyword = ''
  searchForm.value.level = null
  searchForm.value.status = null
  searchForm.value.pageNum = 1
  searchActive.value = false
  reloadTree()
}

const handlePageChange = (page: number) => {
  searchForm.value.pageNum = page
  loadPaged()
}

const handleSizeChange = (size: number) => {
  searchForm.value.pageSize = size
  searchForm.value.pageNum = 1
  loadPaged()
}

/* ------------------------------ 树形懒加载 ------------------------------ */
const treeKey = ref(0)
const treeLoading = ref(false)
const treeData = ref<RegionTreeVO[]>([])

const reloadTree = async () => {
  treeLoading.value = true
  try {
    treeKey.value++
    treeData.value = (await getRegionChildrenApi(null)) || []
  } catch (error) {
    console.error('加载行政区划失败:', error)
  } finally {
    treeLoading.value = false
  }
}

const loadNode = async (row: RegionTreeVO, _treeNode: unknown, resolve: (data: RegionTreeVO[]) => void) => {
  try {
    const list = (await getRegionChildrenApi(row.id)) || []
    resolve(list)
  } catch (error) {
    console.error('加载下级行政区划失败:', error)
    resolve([])
  }
}

/* ------------------------------ 新增 / 编辑 ------------------------------ */
const formVisible = ref(false)
const formIsAdd = ref(true)
const formRegionId = ref<string | null>(null)
const formDefaultParentId = ref<string | null>(null)
const formDefaultParentName = ref<string | null>(null)

const handleAdd = () => {
  formIsAdd.value = true
  formRegionId.value = null
  formDefaultParentId.value = null
  formDefaultParentName.value = null
  formVisible.value = true
}

const handleAddChild = (row: RegionTreeVO) => {
  formIsAdd.value = true
  formRegionId.value = null
  formDefaultParentId.value = row.id
  formDefaultParentName.value = row.name
  formVisible.value = true
}

const handleEdit = (row: RegionTreeVO | RegionVO) => {
  formIsAdd.value = false
  formRegionId.value = row.id
  formDefaultParentId.value = null
  formDefaultParentName.value = null
  formVisible.value = true
}

const refreshCurrentView = async () => {
  if (searchActive.value) {
    if (pagedList.value.length <= 1 && searchForm.value.pageNum > 1) {
      searchForm.value.pageNum--
    }
    await loadPaged()
  } else {
    await reloadTree()
  }
}

const handleFormSubmit = async (formData: RegionFormModel) => {
  const payload = {
    code: formData.code.trim(),
    name: formData.name.trim(),
    shortName: formData.shortName?.trim() || null,
    parentId: formData.parentId || null,
    longitude: formData.longitude,
    latitude: formData.latitude,
    sortOrder: formData.sortOrder ?? 0,
    status: formData.status,
    remark: formData.remark?.trim() || null
  }
  try {
    if (formIsAdd.value) {
      await saveRegionApi(payload)
    } else {
      await updateRegionApi({ ...payload, id: formData.id })
    }
    formVisible.value = false
    await refreshCurrentView()
  } catch {
    // 失败提示已由请求拦截器统一弹出，保持弹窗打开便于修改
  }
}

/* ------------------------------ 删除 ------------------------------ */
const handleDeleteClick = async (row: RegionTreeVO | RegionVO) => {
  const hasChildren = 'hasChildren' in row ? row.hasChildren : undefined
  const message = hasChildren
    ? `确定删除区划「${row.name}」吗？其下所有下级区划将一并删除，不可恢复。`
    : `确定删除区划「${row.name}」吗？若其下仍有下级区划，将一并删除且不可恢复。`
  try {
    await ElMessageBox.confirm(message, '删除行政区划', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await deleteRegionApi(row.id)
    await refreshCurrentView()
  } catch {
    // 失败提示由拦截器统一弹出
  }
}

/* ------------------------------ 导入 ------------------------------ */
const CHUNK_SIZE = 1000
const IMPORT_ERROR_LIMIT = 200

const importVisible = ref(false)
const importing = ref(false)
const importFileList = ref<UploadFile[]>([])
const selectedFile = ref<File | null>(null)
const importResult = ref<{ inserted: number; updated: number; failed: number; errors: string[] } | null>(null)
const importProgress = ref({ done: 0, total: 0 })
const importPercent = computed(() =>
  importProgress.value.total === 0 ? 0 : Math.round((importProgress.value.done / importProgress.value.total) * 100)
)
const importStatus = computed<'success' | 'exception' | undefined>(() => {
  if (!importResult.value || importing.value || importProgress.value.done < importProgress.value.total) return undefined
  return importResult.value.failed > 0 ? 'exception' : 'success'
})
const importFileName = computed(() => selectedFile.value?.name || '')

const resetImportState = () => {
  importFileList.value = []
  selectedFile.value = null
  importResult.value = null
  importProgress.value = { done: 0, total: 0 }
}

const openImportDialog = () => {
  resetImportState()
  importVisible.value = true
}

const handleImportFileChange = (file: UploadFile) => {
  selectedFile.value = (file.raw as File) || null
  importFileList.value = [file]
  importResult.value = null
  importProgress.value = { done: 0, total: 0 }
}

const handleImportFileRemove = () => {
  selectedFile.value = null
  importFileList.value = []
}

const handleImportExceed = () => {
  ElMessage.warning('一次仅支持选择一个文件，请先移除已选文件')
}

const handleImportClose = () => {
  if (importing.value) return
  importVisible.value = false
}

const toNumber = (value: unknown): number | null => {
  if (value === null || value === undefined || value === '') return null
  const num = Number(value)
  return Number.isFinite(num) ? num : null
}

/** 展开 JSON：支持扁平数组、带 children 的嵌套树，以及 code/adcode、name/label 等常见字段别名 */
const flattenRegions = (input: any[], parentCode: string | null = null): ImportRegionItem[] => {
  const result: ImportRegionItem[] = []
  for (const raw of input) {
    if (!raw || typeof raw !== 'object') continue
    const code = String(raw.code ?? raw.adcode ?? raw.value ?? '').trim()
    const name = String(raw.name ?? raw.label ?? '').trim()
    if (!code || !name) continue
    const item: ImportRegionItem = {
      code,
      name,
      shortName: raw.shortName ? String(raw.shortName) : null,
      parentCode: raw.parentCode ? String(raw.parentCode) : parentCode,
      longitude: toNumber(raw.longitude ?? raw.lng ?? raw.center?.lng),
      latitude: toNumber(raw.latitude ?? raw.lat ?? raw.center?.lat),
      sortOrder: toNumber(raw.sortOrder) ?? undefined,
      remark: raw.remark ? String(raw.remark) : null
    }
    result.push(item)
    if (Array.isArray(raw.children) && raw.children.length > 0) {
      result.push(...flattenRegions(raw.children, code))
    }
  }
  return result
}

const handleImport = async () => {
  if (!selectedFile.value || importing.value) return
  importing.value = true
  try {
    const text = await selectedFile.value.text()
    let raw: any
    try {
      raw = JSON.parse(text)
    } catch {
      ElMessage.error('文件不是合法的 JSON')
      return
    }
    const source = Array.isArray(raw)
      ? raw
      : Array.isArray(raw?.data)
        ? raw.data
        : Array.isArray(raw?.regions)
          ? raw.regions
          : null
    if (!source) {
      ElMessage.error('JSON 结构无法识别：需为数组，或以 data / regions 字段包裹的数组')
      return
    }
    const items = flattenRegions(source)
    if (items.length === 0) {
      ElMessage.warning('未解析到有效的行政区划数据（需包含 code 与 name）')
      return
    }
    // 父级先于子级：先按编码长度升序，再按编码字典序
    items.sort((a, b) => a.code.length - b.code.length || (a.code < b.code ? -1 : a.code > b.code ? 1 : 0))

    const acc = { inserted: 0, updated: 0, failed: 0, errors: [] as string[] }
    importResult.value = null
    importProgress.value = { done: 0, total: items.length }

    for (let i = 0; i < items.length; i += CHUNK_SIZE) {
      const chunk = items.slice(i, i + CHUNK_SIZE)
      const res = await importRegionsApi(chunk)
      acc.inserted += res?.inserted || 0
      acc.updated += res?.updated || 0
      acc.failed += res?.failed || 0
      if (res?.errors?.length) {
        acc.errors.push(...res.errors)
        if (acc.errors.length > IMPORT_ERROR_LIMIT) {
          acc.errors = acc.errors.slice(0, IMPORT_ERROR_LIMIT)
        }
      }
      importProgress.value = { done: Math.min(i + CHUNK_SIZE, items.length), total: items.length }
      importResult.value = { ...acc, errors: [...acc.errors] }
    }

    importResult.value = { ...acc, errors: [...acc.errors] }
    if (acc.failed === 0) {
      ElMessage.success(`导入完成：新增 ${acc.inserted} 条，更新 ${acc.updated} 条`)
    } else {
      ElMessage.warning(`导入完成，但有 ${acc.failed} 条未通过校验，详见下方明细`)
    }
    await refreshCurrentView()
  } catch (error) {
    console.error('导入行政区划失败:', error)
  } finally {
    importing.value = false
  }
}

onMounted(() => {
  reloadTree()
})
</script>

<style scoped>
.region-tip {
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}

.import-tips {
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
  line-height: 1.7;
  margin-bottom: var(--radish-space-3);
}

.import-tips p {
  margin: 0 0 var(--radish-space-1);
}

.import-tips code {
  font-family: monospace;
  font-size: var(--radish-font-xs);
  background: var(--radish-bg-bar);
  padding: 1px 4px;
  border-radius: var(--radish-radius-sm);
}

.import-progress {
  margin-top: var(--radish-space-3);
}

.import-count {
  margin-top: var(--radish-space-1);
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.import-result {
  margin-top: var(--radish-space-3);
  padding: var(--radish-space-3);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
  background: var(--radish-bg-card);
  font-size: var(--radish-font-sm);
}

.import-result-summary {
  line-height: 1.6;
}

.import-errors {
  max-height: 180px;
  overflow: auto;
  margin: var(--radish-space-2) 0 0;
  padding-left: var(--radish-space-4);
  font-size: var(--radish-font-xs);
  color: var(--radish-danger);
  line-height: 1.7;
}
</style>
