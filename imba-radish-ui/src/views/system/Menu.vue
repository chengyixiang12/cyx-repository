<template>
  <ListPage title="菜单管理" :loading="loading" :count="menuList.length" :columns="10" :model="searchForm">
    <template #actions>
      <el-button type="primary" @click="handleAdd">
        新增
      </el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="菜单名称/路由" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="菜单类型:">
        <el-select v-model="searchForm.type" placeholder="请选择" clearable style="width: 100px">
          <el-option v-for="(label, value) in menuTypeMap" :key="value" :label="label" :value="value" />
        </el-select>
      </el-form-item>
      <el-form-item label="菜单状态:">
        <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 100px">
          <el-option label="启用" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="menuList" border size="small" style="width: 100%" v-loading="loading && menuList.length > 0" lazy
        :load="loadChildMenus" :tree-props="{ children: 'children', hasChildren: 'hasChild' }" row-key="id" height="100%">
        <el-table-column prop="name" align="left" header-align="center" label="菜单名称" show-overflow-tooltip
          min-width="180" class-name="menu-name-column" />
        <el-table-column label="菜单图标" min-width="70" align="center">
          <template #default="scope">
            <el-icon v-if="scope.row.icon">
              <component :is="scope.row.icon" />
            </el-icon>
            <el-icon v-else>
              <QuestionFilled />
            </el-icon>
          </template>
        </el-table-column>
        <el-table-column prop="type" align="center" label="类型" show-overflow-tooltip width="80">
          <template #default="scope">
            {{ menuTypeMap[scope.row.type || ''] || scope.row.type || '未知' }}
          </template>
        </el-table-column>
        <el-table-column prop="path" align="center" label="路由" show-overflow-tooltip min-width="150" />
        <el-table-column prop="component" align="center" label="组件" show-overflow-tooltip min-width="180" />
        <el-table-column prop="sortOrder" align="center" label="排序" min-width="65" sortable />
        <el-table-column prop="status" label="菜单状态" align="center" min-width="80">
          <template #default="scope">
            <el-switch v-model="scope.row.status" :active-value="'1'" :inactive-value="'0'" active-text="启用"
              inactive-text="停用" inline-prompt @change="handleStatusChange(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column prop="visible" label="显示状态" align="center" min-width="80">
          <template #default="scope">
            <el-switch v-model="scope.row.visible" :active-value="'1'" :inactive-value="'0'" active-text="显示"
              inactive-text="隐藏" inline-prompt @change="handleVisibleChange(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column prop="quickEntryFlag" label="快捷入口" align="center" min-width="80">
          <template #default="scope">
            <el-tag v-if="scope.row.quickEntryFlag === '1'" type="success" size="small">展示</el-tag>
            <el-tag v-else type="info" size="small">不展示</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" min-width="200" align="center">
          <template #default="scope">
            <div class="action-buttons-container">
              <el-button type="primary" @click="handleEdit(scope.row)" class="action-button edit-button">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该菜单吗？" width="280"
                confirm-button-text="确认" cancel-button-text="取消" @confirm="handleDelete(scope.row.id)">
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

  <!-- 新增菜单弹窗 -->
  <menu-form-dialog v-model:visible="addDialogVisible" :is-add="true" v-if="addDialogVisible"
    :on-submit="handleAddSubmit" />

  <!-- 编辑菜单弹窗 -->
  <menu-form-dialog v-model:visible="editDialogVisible" :is-add="false" v-if="editDialogVisible" :menu-id="menuId"
    :on-submit="handleEditSubmit" />
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import { ref, onMounted } from 'vue'
import { QuestionFilled } from '@element-plus/icons-vue'
import {
  addMenuStatusApi,
  updateMenuStatusApi,
  deleteMenuApi,
  pageMenuTreeApi,
  enableMenuApi,
  disableMenuApi,
  menuShowApi,
  menuHideApi
} from '@/api/menu'
import MenuFormDialog from './component/MenuFormDialog.vue'
import { getDictMapApi } from '@/api/dictData'
import { MENU_TYPE_DICT } from '@/config/systemConfig'
import type { SaveMenuDTO, PageMenuTreeDTO, PageMenuTreeVO } from '@/types/menu'

const loading = ref(false)
const menuList = ref<PageMenuTreeVO[]>([])
const total = ref(0)
const menuTypeMap = ref<Record<string, string>>({})

// 弹窗相关状态
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const menuId = ref<string>('')

// 搜索表单
const searchForm = ref<PageMenuTreeDTO>({
  keyword: null,
  status: null,
  type: null,
  parentId: null,
  pageNum: 1,
  pageSize: 10,
})

// 加载菜单类型字典（搜索选项与列表回显共用）
const loadMenuTypeDict = async () => {
  try {
    menuTypeMap.value = await getDictMapApi(MENU_TYPE_DICT) || {}
  } catch (error) {
    console.error('加载菜单类型字典失败:', error)
  }
}

// 加载菜单列表
const loadMenus = async () => {
  try {
    loading.value = true
    const res = await pageMenuTreeApi({ ...searchForm.value, parentId: null })
    menuList.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error('加载菜单列表失败:', error)
  } finally {
    loading.value = false
  }
}

// 懒加载子菜单
const loadChildMenus = async (row: PageMenuTreeVO, treeNode: unknown, resolve: (data: PageMenuTreeVO[]) => void) => {
  try {
    const children = await pageMenuTreeApi({ ...searchForm.value, parentId: row.id, pageNum: 1, pageSize: 1000 })
    resolve(children.records)
  } catch (error) {
    console.error('加载子菜单失败:', error)
    resolve([])
  }
}

// 新增菜单
const handleAdd = () => {
  menuId.value = ''
  addDialogVisible.value = true
}

// 编辑菜单
const handleEdit = (row: PageMenuTreeVO) => {
  menuId.value = row.id
  editDialogVisible.value = true
}

// 提交新增菜单
const handleAddSubmit = async (formData: SaveMenuDTO) => {
  try {
    await addMenuStatusApi(formData)
    addDialogVisible.value = false
    await loadMenus()
  } catch {
    // 失败时不关闭弹窗
  }
}

// 提交编辑菜单
const handleEditSubmit = async (formData: SaveMenuDTO) => {
  try {
    await updateMenuStatusApi(formData)
    editDialogVisible.value = false
    await loadMenus()
  } catch {
    // 失败时不关闭弹窗
  }
}

// 删除菜单
const handleDelete = async (id: string) => {
  await deleteMenuApi(id)
  await loadMenus()
}

// 状态变更
const handleStatusChange = async (row: PageMenuTreeVO) => {
  if (row.status === '1') {
    await enableMenuApi(row.id)
  } else {
    await disableMenuApi(row.id)
  }
  await loadMenus()
}

// 显示状态变更
const handleVisibleChange = async (row: PageMenuTreeVO) => {
  if (row.visible === '1') {
    await menuShowApi(row.id)
  } else {
    await menuHideApi(row.id)
  }
  await loadMenus()
}

// 分页变化
const handlePageChange = (page: number) => {
  searchForm.value.pageNum = page
  loadMenus()
}

// 页面大小变化
const handleSizeChange = (size: number) => {
  searchForm.value.pageSize = size
  searchForm.value.pageNum = 1
  loadMenus()
}

// 搜索
const handleSearch = () => {
  searchForm.value.pageNum = 1
  loadMenus()
}

const resetSearch = () => {
  searchForm.value.status = null
  searchForm.value.type = null
  searchForm.value.keyword = null
  loadMenus()
}

onMounted(async () => {
  await loadMenuTypeDict()
  loadMenus()
})
</script>

<style scoped>
/* 树形菜单名称列左对齐：各行展开图标从同一位置起始，层级仅通过缩进区分 */
:deep(.menu-name-column .cell) {
  padding-left: 12px;
  text-align: left;
}

:deep(.menu-name-column .el-table__expand-icon) {
  margin-right: 4px;
}
</style>