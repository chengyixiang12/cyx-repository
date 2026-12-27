<template>
  <ListPage title="公告管理" :loading="loading" :count="announcementList.length" :columns="7" :model="searchForm">
    <template #actions>
      <el-button type="primary" @click="handleAdd">新增</el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="标题/内容" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="状态:">
        <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 100px">
          <el-option label="发布" :value="ANNOUNCEMENT_STATUS.PUBLISHED" />
          <el-option label="草稿" :value="ANNOUNCEMENT_STATUS.DRAFT" />
        </el-select>
      </el-form-item>
      <el-form-item label="公布时间:">
        <el-date-picker v-model="timeRange" type="datetimerange" range-separator="至"
          start-placeholder="开始时间" end-placeholder="结束时间"
          value-format="YYYY-MM-DD HH:mm:ss" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="announcementList" border size="small" style="width: 100%"
      v-loading="loading && announcementList.length > 0" :row-class-name="tableRowClassName" height="100%">
      <el-table-column label="序号" min-width="55" align="center">
        <template #default="scope">
          {{ (searchForm.pageNum - 1) * searchForm.pageSize + scope.$index + 1 }}
        </template>
      </el-table-column>
      <el-table-column prop="title" label="公告标题" min-width="180" align="center" show-overflow-tooltip>
        <template #default="scope">
          <el-link type="primary" @click="previewRow = scope.row">{{ scope.row.title }}</el-link>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" min-width="90" align="center">
        <template #default="scope">
          <el-switch :model-value="scope.row.status" :active-value="ANNOUNCEMENT_STATUS.PUBLISHED"
            :inactive-value="ANNOUNCEMENT_STATUS.DRAFT" active-text="发布" inactive-text="草稿" inline-prompt
            @change="(value: number | string | boolean) => changeStatus(scope.row, Number(value))" />
        </template>
      </el-table-column>
      <el-table-column prop="publishTime" label="公布时间" min-width="160" align="center" show-overflow-tooltip />
      <el-table-column prop="sortOrder" label="排序" min-width="70" align="center" show-overflow-tooltip />
      <el-table-column prop="createTime" label="创建时间" min-width="160" align="center" show-overflow-tooltip />
      <el-table-column label="操作" min-width="180" align="center">
        <template #default="scope">
          <div class="action-buttons-container">
            <el-button type="primary" class="action-button edit-button" @click="handleEdit(scope.row)">编辑</el-button>
            <el-popconfirm title="确认删除该公告吗？" width="220" confirm-button-text="确认" cancel-button-text="取消"
              @confirm="deleteAnnouncement(scope.row.id)">
              <template #reference>
                <el-button type="danger" class="action-button delete-button">删除</el-button>
              </template>
            </el-popconfirm>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <template #footer>
      <el-pagination :current-page="searchForm.pageNum" :page-size="searchForm.pageSize" :total="total"
        layout="total, sizes, prev, pager, next, jumper" @current-change="handlePageChange"
        @size-change="handleSizeChange" />
    </template>
  </ListPage>

  <announcement-form-dialog v-model:visible="addDialogVisible" :is-add="true" v-if="addDialogVisible"
    :on-submit="handleAddSubmit" />
  <announcement-form-dialog v-model:visible="editDialogVisible" :is-add="false" v-if="editDialogVisible"
    :announcement-id="announcementId" :on-submit="handleEditSubmit" />

  <el-dialog v-model="previewVisible" title="公告内容" width="50vw">
    <template v-if="previewRow">
      <div class="preview-title">{{ previewRow.title }}</div>
      <div class="preview-meta">公布时间：{{ previewRow.publishTime }} ｜ 状态：{{ previewRow.status === ANNOUNCEMENT_STATUS.PUBLISHED ? '发布' : '草稿' }}</div>
      <div class="preview-context">{{ previewRow.context }}</div>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import { computed, onMounted, ref } from 'vue'
import {
  deleteAnnouncementApi,
  editAnnouncementApi,
  getAnnouncementsApi,
  saveAnnouncementApi,
  updateAnnouncementStatusApi
} from '@/api/announcement'
import { ANNOUNCEMENT_STATUS, type AnnouncementVO, type PageAnnouncementDTO, type SaveAnnouncementDTO } from '@/types/announcement'
import AnnouncementFormDialog from './component/AnnouncementFormDialog.vue'

const loading = ref(false)
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const announcementId = ref('')
const previewRow = ref<AnnouncementVO | null>(null)
const previewVisible = computed({
  get: () => previewRow.value !== null,
  set: (value: boolean) => {
    if (!value) previewRow.value = null
  }
})

const announcementList = ref<AnnouncementVO[]>([])
const searchForm = ref<PageAnnouncementDTO>({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: null
})
const total = ref(0)
// 公布时间范围：[开始时间, 结束时间]
const timeRange = ref<[string, string] | null>(null)

const handleSearch = async () => {
  loading.value = true
  try {
    const query: PageAnnouncementDTO = {
      ...searchForm.value,
      publishStartTime: timeRange.value?.[0] || null,
      publishEndTime: timeRange.value?.[1] || null
    }
    const res = await getAnnouncementsApi(query)
    announcementList.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  addDialogVisible.value = true
}

const handleEdit = (row: AnnouncementVO) => {
  announcementId.value = row.id
  editDialogVisible.value = true
}

const deleteAnnouncement = async (id: string) => {
  await deleteAnnouncementApi(id)
  await handleSearch()
}

// 后端返回 msg 时由响应拦截器统一提示，前端不做二次提示
const changeStatus = async (row: AnnouncementVO, status: number) => {
  await updateAnnouncementStatusApi({ id: row.id, status })
  await handleSearch()
}

const handleAddSubmit = async (formData: SaveAnnouncementDTO) => {
  try {
    await saveAnnouncementApi(formData)
    addDialogVisible.value = false
    await handleSearch()
  } catch {
    // 失败时不关闭弹窗
  }
}

const handleEditSubmit = async (formData: SaveAnnouncementDTO) => {
  try {
    await editAnnouncementApi({ ...formData, id: announcementId.value })
    editDialogVisible.value = false
    await handleSearch()
  } catch {
    // 失败时不关闭弹窗
  }
}

const resetSearch = () => {
  searchForm.value = {
    keyword: '',
    status: null,
    pageNum: 1,
    pageSize: 10
  }
  timeRange.value = null
  void handleSearch()
}

const handlePageChange = (val: number) => {
  searchForm.value.pageNum = val
  void handleSearch()
}

const handleSizeChange = (val: number) => {
  searchForm.value.pageSize = val
  void handleSearch()
}

const tableRowClassName = ({ rowIndex }: { rowIndex: number }) => {
  return rowIndex % 2 === 0 ? 'even-row' : 'odd-row'
}

onMounted(() => {
  void handleSearch()
})
</script>

<style scoped>
.keyword-input {
  width: 200px;
}

.preview-title {
  font-size: var(--radish-font-md);
  font-weight: 600;
  color: var(--radish-text-primary);
  margin-bottom: 8px;
}

.preview-meta {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  margin-bottom: 16px;
}

.preview-context {
  font-size: var(--radish-font-base);
  color: var(--radish-text-regular);
  white-space: pre-wrap;
  line-height: 1.7;
}
</style>
