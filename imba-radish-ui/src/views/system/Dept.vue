<template>
  <ListPage title="部门管理" :loading="loading" :count="flatTree.length" :columns="7" :model="searchForm">
    <template #actions>
      <el-button type="primary" @click="handleAdd" class="add-button">
        新增
      </el-button>
      <el-button type="primary" @click="handleExport" class="export-button">
        导出
      </el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="部门名称/部门编码" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="父级:">
        <el-tree-select v-model="searchForm.parentId" :data="deptTree" check-strictly filterable clearable
          :props="treeProps" node-key="id" placeholder="全部部门" class="parent-select" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="displayTree" border size="small" style="width: 100%" v-loading="loading && deptTree.length > 0"
      row-key="id" :tree-props="{ children: 'children' }" default-expand-all highlight-current-row
      @selection-change="handleSelectionChange" height="100%">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" min-width="60" align="center" type="index" />
      <el-table-column prop="name" label="部门名称" show-overflow-tooltip min-width="200" />
      <el-table-column prop="code" label="部门编码" show-overflow-tooltip min-width="150" align="center" />
      <el-table-column label="部门层级" min-width="100" align="center">
        <template #default="{ row }">
          {{ formatLevel(row._level) }}
        </template>
      </el-table-column>
      <el-table-column label="负责人" min-width="140" align="center" show-overflow-tooltip>
        <template #default="{ row }">
          {{ row.leaderName || '-' }}
        </template>
      </el-table-column>
      <el-table-column label="操作" min-width="180" align="center">
        <template #default="scope">
          <div class="action-buttons-container">
            <el-button type="primary" @click="handleEdit(scope.row)" class="action-button edit-button">
              编辑
            </el-button>
            <el-button type="danger" class="action-button delete-button" @click="handleDeleteClick(scope.row)">
              删除
            </el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <template #footer>
      <span class="tree-tip">共 {{ flatTree.length }} 个部门 · 点击箭头展开/折叠下级</span>
    </template>
  </ListPage>

  <!-- 新增部门弹窗 -->
  <dept-form-dialog v-model:visible="addDialogVisible" :is-add="true" v-if="addDialogVisible"
    @submit="handleAddSubmit" />

  <!-- 编辑部门弹窗 -->
  <dept-form-dialog v-model:visible="editDialogVisible" :is-add="false" v-if="editDialogVisible" :dept-id="deptId"
    @submit="handleEditSubmit" />
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDeptTreeApi,
  deleteDeptApi,
  saveDeptApi,
  updateDeptApi,
  exportDept
} from '@/api/dept'
import type { DeptTreeNode, SaveDeptDTO } from '@/types/dept'
import DeptFormDialog from './component/DeptFormDialog.vue'
import { download } from '@/utils/download'

const loading = ref(false)
const deptTree = ref<DeptTreeNode[]>([])
const selectedRows = ref<DeptTreeNode[]>([])

// 树选择器配置（与 DeptFormDialog 保持一致）
const treeProps = {
  value: 'id',
  label: 'name',
  children: 'children'
}

// 弹窗相关状态
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const deptId = ref<string>('')

// 搜索表单（树形展示改为前端过滤，不再走分页接口）
const searchForm = ref({
  keyword: '',
  parentId: null as string | null
})
// 实际过滤条件：点「查询」才应用，与其他页面行为一致
const appliedKeyword = ref('')
const appliedParentId = ref<string | null>(null)

// 层级数字转中文
const formatLevel = (level?: number) => {
  if (!level) return '-'
  const labels = ['一级', '二级', '三级', '四级', '五级', '六级', '七级', '八级', '九级', '十级']
  return labels[level - 1] ?? `${level}级`
}

// 递归给每个节点标注层级（后端树节点不含 level）
const markLevel = (nodes: DeptTreeNode[], level = 1) => {
  nodes.forEach(node => {
    node._level = level
    markLevel(node.children || [], level + 1)
  })
}

// 拉平树，用于统计总数
const flattenTree = (nodes: DeptTreeNode[]): DeptTreeNode[] =>
  nodes.flatMap(node => [node, ...flattenTree(node.children || [])])

const flatTree = computed(() => flattenTree(deptTree.value))

// 按父级 + 关键字过滤树：命中节点时保留其祖先链，保证层级完整
const filterTree = (nodes: DeptTreeNode[], keyword: string): DeptTreeNode[] => {
  if (!keyword) return nodes
  return nodes.reduce<DeptTreeNode[]>((acc, node) => {
    const children = filterTree(node.children || [], keyword)
    const matched = node.name.includes(keyword) || node.code.includes(keyword)
    if (matched || children.length) {
      acc.push({ ...node, children })
    }
    return acc
  }, [])
}

const displayTree = computed(() => {
  let tree = deptTree.value
  if (appliedParentId.value) {
    const parent = flatTree.value.find(node => node.id === appliedParentId.value)
    tree = parent ? [parent] : []
  }
  return filterTree(tree, appliedKeyword.value)
})

// 新增部门
const handleAdd = () => {
  addDialogVisible.value = true
}

// 编辑部门
const handleEdit = (row: DeptTreeNode) => {
  deptId.value = row.id
  editDialogVisible.value = true
}

// 提交新增部门
const handleAddSubmit = async (formData: SaveDeptDTO) => {
  try {
    await saveDeptApi({
      code: formData.code,
      name: formData.name,
      sortOrder: formData.sortOrder || 0,
      parentId: formData.parentId,
      leaderId: formData.leaderId ?? null
    })
    addDialogVisible.value = false
    await loadDepts()
  } catch (e) {
    // 失败时不关闭弹窗
  }
}

// 提交编辑部门
const handleEditSubmit = async (formData: SaveDeptDTO) => {
  try {
    await updateDeptApi({
      id: deptId.value,
      code: formData.code,
      name: formData.name,
      sortOrder: formData.sortOrder || 0,
      parentId: formData.parentId,
      leaderId: formData.leaderId ?? null
    })
    editDialogVisible.value = false
    await loadDepts()
  } catch (e) {
    // 失败时不关闭弹窗
  }
}

// 加载完整部门树（整树渲染，不再分页）
const loadDepts = async () => {
  try {
    loading.value = true
    const tree = (await getDeptTreeApi(null)) || []
    markLevel(tree)
    deptTree.value = tree
  } catch (error) {
    console.error('加载部门树失败:', error)
  } finally {
    loading.value = false
  }
}

// 统计该部门下所有层级（含子、孙）的部门数量
const countDescendants = (node: DeptTreeNode): number =>
  (node.children || []).reduce((sum, child) => sum + 1 + countDescendants(child), 0)

// 删除前提示：说明会级联删除下级部门，以及部门内有用户时会被拒绝
const handleDeleteClick = async (row: DeptTreeNode) => {
  const node = flatTree.value.find(item => item.id === row.id)
  const descendantCount = node ? countDescendants(node) : 0

  const message = descendantCount > 0
    ? `确定删除部门「${row.name}」吗？其下 ${descendantCount} 个下级部门将一并删除，不可恢复；若其中仍有用户，将拒绝删除。`
    : `确定删除部门「${row.name}」吗？若该部门下仍有用户，将拒绝删除。`

  try {
    await ElMessageBox.confirm(message, '删除部门', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return // 用户取消
  }

  await handleDelete(row.id)
}

// 删除部门
const handleDelete = async (id: string) => {
  try {
    await deleteDeptApi(id)
    ElMessage.success('删除成功')
    await loadDepts()
  } catch (error) {
    // 失败提示（如“部门下还有用户”）已由请求拦截器统一弹出，这里只保证树不刷新
  }
}

// 搜索（前端过滤：点查询才应用条件）
const handleSearch = () => {
  appliedKeyword.value = searchForm.value.keyword.trim()
  appliedParentId.value = searchForm.value.parentId
}

// 重置搜索
const resetSearch = () => {
  searchForm.value.keyword = ''
  searchForm.value.parentId = null
  appliedKeyword.value = ''
  appliedParentId.value = null
}

// 导出部门
const handleExport = async () => {
  const ids = selectedRows.value.map(row => row.id)
  try {
    if (ids.length === 0) {
      await ElMessageBox.confirm('未勾选任何部门，将导出全部部门。是否继续？', '导出部门', {
        confirmButtonText: '导出全部',
        cancelButtonText: '取消',
        type: 'info'
      })
    }
    const { blob, filename } = await exportDept(ids, '部门数据')
    download(blob, filename)
    ElMessage.success(ids.length > 0 ? '导出成功' : '已导出全部部门')
  } catch (error) {
    // confirm 取消会走进这里，只有非取消的才记录
    if (error !== 'cancel' && (error as any)?.message !== 'cancel') {
      console.error('导出部门失败:', error)
    }
  }
}

// 选择变化
const handleSelectionChange = (rows: DeptTreeNode[]) => {
  selectedRows.value = rows
}

// 初始化加载
onMounted(() => {
  loadDepts()
})
</script>

<style scoped>
.parent-select {
  width: 200px;
}

.tree-tip {
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}
</style>
