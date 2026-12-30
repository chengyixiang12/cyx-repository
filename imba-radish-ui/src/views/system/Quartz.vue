<template>
  <ListPage title="定时任务" :loading="loading" :count="jobList.length" :columns="9" :model="searchForm">
    <template #actions>
      <el-button type="primary" @click="handleAdd">新增</el-button>
    </template>

    <template #search>
      <el-form-item label="关键字:">
        <el-input v-model="searchForm.keyword" placeholder="任务名称/任务组" clearable class="keyword-input" />
      </el-form-item>
      <el-form-item label="任务状态:">
        <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 100px">
          <el-option label="启用" :value="1" />
          <el-option label="暂停" :value="0" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="jobList" border size="small" style="width: 100%" v-loading="loading && jobList.length > 0" height="100%">
        <el-table-column label="序号" min-width="50" align="center">
          <template #default="scope">
            {{ (searchForm.pageNum - 1) * searchForm.pageSize + scope.$index + 1 }}
          </template>
        </el-table-column>
        <el-table-column prop="jobName" align="center" label="任务名称" show-overflow-tooltip />
        <el-table-column prop="jobGroup" align="center" label="任务组" show-overflow-tooltip />
        <el-table-column prop="jobClassName" align="center" label="作业执行类" show-overflow-tooltip />
        <el-table-column prop="scheduleType" align="center" label="调度类型" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" align="center" min-width="70">
          <template #default="scope">
            <el-switch v-model="scope.row.status" :active-value="1" :inactive-value="0" active-text="启动"
              inactive-text="停止" inline-prompt @change="handleStatusChange(scope.row)" />
          </template>
        </el-table-column>
        <el-table-column label="执行记录" align="center" min-width="180">
          <template #default="scope">
            <span>
              <el-tag type="success" size="small" style="margin-right: 4px">
                成功 {{ scope.row.successNum ?? 0 }}
              </el-tag>
              <el-tag type="danger" size="small" style="margin-right: 4px">
                失败 {{ scope.row.failNum ?? 0 }}
              </el-tag>
              <el-tag type="warning" size="small">
                执行中 {{ scope.row.executingNum ?? 0 }}
              </el-tag>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" align="center" label="备注" show-overflow-tooltip />
        <el-table-column label="操作" min-width="240" align="center">
          <template #default="scope">
            <div class="action-buttons-container">
              <el-popconfirm title="确认执行？" confirm-button-text="确认" cancel-button-text="取消"
                @confirm="handleExecute(scope.row.id)">
                <template #reference>
                  <el-button type="primary" :disabled="scope.row.status == 0" class="action-button">
                    执行
                  </el-button>
                </template>
              </el-popconfirm>
              <el-button type="primary" @click="handleEdit(scope.row.id)"
                :disabled="scope.row.status == 1" class="action-button">
                编辑
              </el-button>
              <el-popconfirm title="确认删除该任务吗？其执行记录会一并删除" width="280" confirm-button-text="确认"
                cancel-button-text="取消" @confirm="handleDelete(scope.row.id)">
                <template #reference>
                  <el-button type="danger" class="action-button">
                    删除
                  </el-button>
                </template>
              </el-popconfirm>
              <el-button type="info" class="action-button" @click="handleViewRecords(scope.row)">
                记录
              </el-button>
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

  <!-- 新增任务弹窗 -->
  <job-form-dialog v-model:visible="addDialogVisible" :is-add="true" v-if="addDialogVisible"
    :on-submit="handleAddSubmit" />

  <!-- 编辑任务弹窗 -->
  <job-form-dialog v-model:visible="editDialogVisible" :is-add="false" v-if="editDialogVisible" :job-id="jobId"
    :on-submit="handleEditSubmit" />
</template>

<script setup lang="ts">
import ListPage from '@/components/layout/ListPage.vue'
import { ref, onMounted } from 'vue'
import JobFormDialog from './component/JobFormDialog.vue'
import { getQuartzTasksApi, createJobApi, startJobApi, stopJobApi, editJobApi, deleteJobApi, execImmediately } from '@/api/quartz'
import { SaveJobDTO, GetQuartzTasksDTO, GetQuartzTasksVO } from '@/types/quartz'
import router from '@/router/routers'
import { showMessage } from '@/utils/message'

// 首帧即进入骨架态, 避免空数据先闪出「暂无数据」再切骨架 (骨架条件: loading && count===0)
const loading = ref(true)
const jobList = ref<GetQuartzTasksVO[]>([])

const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const jobId = ref<number | null>(null)

const searchForm = ref<GetQuartzTasksDTO>({
  keyword: '',
  status: null,
  pageNum: 1,
  pageSize: 10
})
const total = ref(0)

// 加载任务列表
const loadJobs = async () => {
  try {
    loading.value = true;
    const res = await getQuartzTasksApi(searchForm.value);
    jobList.value = res.records;
    total.value = res.total;
  } finally {
    loading.value = false;
  }
}

// 新增任务
const handleAdd = () => {
  addDialogVisible.value = true
}

// 编辑任务
const handleEdit = (id: number) => {
  jobId.value = id
  editDialogVisible.value = true
}

// 提交新增任务
const handleAddSubmit = async (formData: SaveJobDTO) => {
  try {
    await createJobApi(formData);
    addDialogVisible.value = false
    await loadJobs();
  } catch {
    // 失败时不关闭弹窗
  }
}

// 提交编辑任务
const handleEditSubmit = async (formData: SaveJobDTO) => {
  try {
    await editJobApi(formData)
    editDialogVisible.value = false
    await loadJobs()
  } catch {
    // 失败时不关闭弹窗
  }
}

// 删除任务
const handleDelete = async (id: string) => {
  await deleteJobApi(id)
  await loadJobs()
}

// 状态变更处理
const handleStatusChange = async (row: GetQuartzTasksVO) => {
  if (row.status === 1) {
    await startJobApi(row.id)
  } else {
    await stopJobApi(row.id)
  }
  await loadJobs()
}

// 查看执行记录
const handleViewRecords = (row: GetQuartzTasksVO) => {
  // 路由由后端菜单驱动, 菜单未配置时 push 按 name 跳转会直接抛异常
  if (router.hasRoute('quartzRecord')) {
    router.push({ name: 'quartzRecord', query: { id: row.id } })
  } else {
    showMessage('未找到"执行记录"页面, 请检查菜单管理中是否已配置 path 为 /quartzRecord 的菜单', 'warning')
  }
}

// 分页变化
const handlePageChange = (page: number) => {
  searchForm.value.pageNum = page
  loadJobs()
}

const handleSizeChange = (size: number) => {
  searchForm.value.pageSize = size
  loadJobs()
}

// 搜索
const handleSearch = () => {
  searchForm.value.pageNum = 1
  loadJobs()
}

const resetSearch = () => {
  searchForm.value.status = null
  searchForm.value.keyword = ''
  loadJobs()
}

// 立即执行
const handleExecute = async (id: string) => {
  await execImmediately(id)
}

onMounted(() => {
  loadJobs()
})
</script>

<style scoped>

</style>