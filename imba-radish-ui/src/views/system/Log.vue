<template>
    <ListPage title="日志管理" :loading="loading" :count="logList.length" :columns="10" :model="searchForm">
    <template #search>
      <el-form-item label="关键字:">
          <el-input v-model="searchForm.keyword" placeholder="模块名称/请求ip/访问路径" clearable
              class="keyword-input" />
      </el-form-item>
      <el-form-item label="日志级别:">
          <el-select v-model="searchForm.logLevel" placeholder="请选择" clearable
              style="width: 100px">
              <el-option label="普通" :value="1" />
              <el-option label="警告" :value="2" />
              <el-option label="错误" :value="3" />
          </el-select>
      </el-form-item>

      <el-form-item label="创建时间:">
          <el-date-picker v-model="timeRange" type="datetimerange" range-separator="至"
              start-placeholder="开始时间" end-placeholder="结束时间"
              value-format="YYYY-MM-DD HH:mm:ss" />
      </el-form-item>

      <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button type="primary" @click="resetSearch">重置</el-button>
      </el-form-item>
    </template>

    <el-table :data="logList" border size="small" style="width: 100%" v-loading="loading && logList.length > 0" height="100%">
                <el-table-column label="序号" min-width="50" align="center">
                    <template #default="scope">
                        {{ (searchForm.pageNum - 1) * searchForm.pageSize + scope.$index + 1 }}
                    </template>
                </el-table-column>
                <el-table-column prop="moduleName" align="center" label="模块名称" show-overflow-tooltip />
                <el-table-column prop="nickname" align="center" label="创建人" show-overflow-tooltip />
                <el-table-column prop="createTime" min-width="120" align="center" label="创建时间" show-overflow-tooltip />
                <el-table-column prop="logLevel" align="center" label="日志级别" show-overflow-tooltip>
                    <template #default="scope">
                        <el-tag :type="logLevelTagType(scope.row.logLevel)" size="small">
                            {{ logLevelText(scope.row.logLevel) }}
                        </el-tag>
                    </template>
                </el-table-column>
                <el-table-column prop="executionTime" align="center" label="耗时（ms）" min-width="90" />
                <el-table-column prop="requestMethod" align="center" label="请求方法" />
                <el-table-column prop="statusCode" align="center" label="状态码" />
                <el-table-column prop="operationDesc" align="center" label="操作描述" show-overflow-tooltip />
                <el-table-column label="操作" min-width="140" align="center">
                    <template #default="scope">
                        <div class="action-buttons-container">
                            <el-button 
                                type="primary" 
                                @click="handleView(scope.row)"
                                class="action-button"
                            >
                                查看
                            </el-button>
                            <el-popconfirm 
                                title="确认删除该日志吗？" 
                                confirm-button-text="确认" 
                                cancel-button-text="取消"
                                @confirm="handleDelete(scope.row.id)"
                            >
                                <template #reference>
                                    <el-button 
                                        type="danger" 
                                        class="action-button"
                                    >
                                        删除
                                    </el-button>
                                </template>
                            </el-popconfirm>
                        </div>
                    </template>
                </el-table-column>
            </el-table>

    <template #footer>
      <el-pagination :current-page="searchForm.pageNum" :page-size="searchForm.pageSize"
          :total="total" :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper" @current-change="handlePageChange"
          @size-change="handleSizeChange" />
    </template>
  </ListPage>
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import { ref, onMounted } from 'vue'
import dayjs from 'dayjs'
import { getLogsApi, deleteLogApi } from '@/api/log'
import type { LogDTO, LogsVO } from '@/types/log'
import { useRouter } from 'vue-router'

// 默认查询当天：[当天 00:00:00, 当天 23:59:59]
const getTodayRange = (): [string, string] => {
    const today = dayjs()
    return [
        today.startOf('day').format('YYYY-MM-DD HH:mm:ss'),
        today.endOf('day').format('YYYY-MM-DD HH:mm:ss')
    ]
}

const loading = ref(false)
const logList = ref<LogsVO[]>([])
const total = ref(0)
const router = useRouter()
// 创建时间范围：[开始时间, 结束时间]，默认当天
const timeRange = ref<[string, string] | null>(getTodayRange())

// 搜索表单
const searchForm = ref<LogDTO>({
    keyword: '',
    requestMethod: '',
    statusCode: null,
    startTime: '',
    endTime: '',
    logLevel: '',
    pageNum: 1,
    pageSize: 10,
})

const logLevelText = (level: string) => {
    switch (level) {
        case '1':
            return '普通';
        case '2':
            return '警告';
        case '3':
            return '错误';
        default:
            return '未知';
    }
};

// 级别标签配色：普通灰(info) / 警告橙(warning) / 错误红(danger)，与日志详情页保持一致
const logLevelTagType = (level: string) => {
    switch (level) {
        case '2':
            return 'warning';
        case '3':
            return 'danger';
        default:
            return 'info';
    }
};

// 加载日志列表
const loadLogs = async () => {
    try {
        loading.value = true
        const query: LogDTO = {
            ...searchForm.value,
            startTime: timeRange.value?.[0] || '',
            endTime: timeRange.value?.[1] || ''
        }
        const res = await getLogsApi(query)
        logList.value = res.records || []
        total.value = res.total || 0
    } catch (error) {
        console.error('加载菜单列表失败:', error)
    } finally {
        loading.value = false
    }
}

// 查看日志详情
const handleView = (row: LogsVO) => {
    router.push({ name: 'logDetail', query: { id: row.id } })
}

// 删除菜单
const handleDelete = async (id: string) => {
    await deleteLogApi(id)
    loadLogs()
}

// 分页变化
const handlePageChange = (page: number) => {
    searchForm.value.pageNum = page
    handleSearch()
}

const handleSizeChange = (size: number) => {
    searchForm.value.pageSize = size
    handleSearch()
}

// 搜索
const handleSearch = () => {
    loadLogs()
}

const resetSearch = () => {
    searchForm.value.requestMethod = ''
    searchForm.value.statusCode = null
    searchForm.value.keyword = ''
    searchForm.value.startTime = ''
    searchForm.value.endTime = ''
    timeRange.value = getTodayRange()
    searchForm.value.logLevel = ''
    loadLogs()
}

onMounted(() => {
    loadLogs()
})
</script>

<style scoped>

</style>