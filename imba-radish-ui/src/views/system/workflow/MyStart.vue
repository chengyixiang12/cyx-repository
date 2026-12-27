<template>
    <ListPage title="我发起的" :loading="loading" :count="instanceList.length" :columns="10" :model="searchForm">
        <template #actions>
            <el-button type="primary" @click="openStartDialog">发起流程</el-button>
        </template>
        <template #search>
            <el-form-item label="关键字:">
                <el-input v-model="searchForm.keyword" placeholder="流程名称/标题" clearable class="keyword-input" />
            </el-form-item>
            <el-form-item label="状态:">
                <el-select v-model="searchForm.status" placeholder="请选择" clearable style="width: 120px">
                    <el-option label="运行中" :value="1" />
                    <el-option label="已完成" :value="2" />
                    <el-option label="已终止" :value="3" />
                </el-select>
            </el-form-item>
            <el-form-item label="发起时间:">
                <el-date-picker v-model="timeRange" type="datetimerange" range-separator="至"
                    start-placeholder="开始时间" end-placeholder="结束时间"
                    value-format="YYYY-MM-DD HH:mm:ss" />
            </el-form-item>
            <el-form-item>
                <el-button type="primary" @click="handleSearch">查询</el-button>
                <el-button type="primary" @click="resetSearch">重置</el-button>
            </el-form-item>
        </template>

        <el-table :data="instanceList" border size="small" style="width: 100%"
            v-loading="loading && instanceList.length > 0" height="100%">
            <el-table-column label="序号" min-width="50" align="center">
                <template #default="scope">
                    {{ (searchForm.pageNum - 1) * searchForm.pageSize + scope.$index + 1 }}
                </template>
            </el-table-column>
            <el-table-column prop="processName" align="center" label="流程名称" show-overflow-tooltip />
            <el-table-column prop="title" align="center" label="流程标题" show-overflow-tooltip />
            <el-table-column prop="businessKey" align="center" label="业务标识" show-overflow-tooltip />
            <el-table-column label="状态" align="center">
                <template #default="scope">
                    <el-tag :type="statusTagType(scope.row.status)" size="small">{{ statusText(scope.row.status) }}</el-tag>
                </template>
            </el-table-column>
            <el-table-column prop="currentNode" align="center" label="当前节点" show-overflow-tooltip>
                <template #default="scope">
                    {{ scope.row.currentNode || '-' }}
                </template>
            </el-table-column>
            <el-table-column prop="currentAssigneeNickname" align="center" label="当前待办人" show-overflow-tooltip>
                <template #default="scope">
                    {{ scope.row.currentAssigneeNickname || '-' }}
                </template>
            </el-table-column>
            <el-table-column prop="createTime" min-width="150" align="center" label="发起时间" show-overflow-tooltip />
            <el-table-column prop="endTime" min-width="150" align="center" label="结束时间" show-overflow-tooltip>
                <template #default="scope">
                    {{ scope.row.endTime || '-' }}
                </template>
            </el-table-column>
            <el-table-column label="操作" min-width="140" align="center">
                <template #default="scope">
                    <div class="action-buttons-container">
                        <el-button type="primary" class="action-button" @click="openTrace(scope.row)">跟踪</el-button>
                        <el-button v-if="scope.row.canDelete === 1" type="danger" class="action-button"
                            @click="handleDelete(scope.row)">删除</el-button>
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

    <!-- 发起流程弹窗 -->
    <el-dialog v-model="startDialogVisible" title="发起流程" width="520px" destroy-on-close>
        <el-form :model="startForm" label-width="90px">
            <el-form-item label="流程标识:" required>
                <el-select v-model="startForm.processKey" filterable clearable placeholder="请选择流程"
                    :filter-method="filterProcessOptions" @change="handleProcessChange" style="width: 100%">
                    <el-option v-for="item in filteredProcessOptions" :key="item.processKey" :label="item.processKey"
                        :value="item.processKey">
                        <div class="process-option">
                            <span>{{ item.processKey }}</span>
                            <span class="process-option-label">{{ item.processName }}</span>
                        </div>
                    </el-option>
                </el-select>
                <div class="form-tip">审批人由流程设计器的节点配置决定，发起后将按流程定义依次流转</div>
            </el-form-item>
            <el-form-item label="流程名称:" required>
                <el-input v-model="startForm.processName" maxlength="100" readonly placeholder="选择流程标识后自动带出" />
            </el-form-item>
            <el-form-item label="流程标题:">
                <el-input v-model="startForm.title" maxlength="200" placeholder="选填，默认同流程名称" />
            </el-form-item>
            <el-form-item label="业务标识:" :required="businessKeyRequired">
                <el-input v-model="startForm.businessKey" maxlength="128"
                    :placeholder="businessKeyRequired ? '必填，业务单据id' : '选填，业务单据id'" />
                <div v-if="currentProcess?.description" class="form-tip">{{ currentProcess.description }}</div>
            </el-form-item>
            <el-form-item label="发起备注:">
                <el-input v-model="startForm.comment" type="textarea" :rows="3" maxlength="500" show-word-limit
                    placeholder="选填" />
            </el-form-item>
        </el-form>
        <template #footer>
            <el-button @click="startDialogVisible = false">取消</el-button>
            <el-button type="primary" :loading="submitting" @click="submitStart">发起</el-button>
        </template>
    </el-dialog>

    <!-- 流程跟踪抽屉 -->
    <TraceDrawer v-model="traceVisible" :instance-id="traceInstanceId" />
</template>

<script lang="ts" setup>
import ListPage from '@/components/layout/ListPage.vue'
import TraceDrawer from './components/TraceDrawer.vue'
import { computed, ref, onMounted } from 'vue'
import dayjs from 'dayjs'
import { ElMessageBox } from 'element-plus'
import { deleteWorkflowInstanceApi, getMyWorkflowInstancesApi, startWorkflowApi } from '@/api/workflow'
import { getProcessOptionsApi } from '@/api/process'
import type { WfInstancesVO, GetMyInstancesDTO } from '@/types/workflow'
import type { WfProcessOptionVO } from '@/types/process'
import { showMessage } from '@/utils/message'

// 默认查询当月：[当月 1 日 00:00:00, 当月最后一天 23:59:59]
const getMonthRange = (): [string, string] => {
    const now = dayjs()
    return [
        now.startOf('month').format('YYYY-MM-DD HH:mm:ss'),
        now.endOf('month').format('YYYY-MM-DD HH:mm:ss')
    ]
}

const loading = ref(false)
const submitting = ref(false)
const instanceList = ref<WfInstancesVO[]>([])
const total = ref(0)
// 发起时间范围：[开始时间, 结束时间]，默认当月
const timeRange = ref<[string, string] | null>(getMonthRange())

// 搜索表单
const searchForm = ref({
    keyword: '',
    status: null as number | null,
    pageNum: 1,
    pageSize: 10
})

const statusText = (status: number) => {
    switch (status) {
        case 1: return '运行中'
        case 2: return '已完成'
        case 3: return '已终止'
        default: return '未知'
    }
}

const statusTagType = (status: number) => {
    switch (status) {
        case 1: return 'primary'
        case 2: return 'success'
        case 3: return 'danger'
        default: return 'info'
    }
}

// 加载我发起的列表
const loadInstances = async () => {
    try {
        loading.value = true
        const query: GetMyInstancesDTO = {
            ...searchForm.value,
            createStartTime: timeRange.value?.[0] || null,
            createEndTime: timeRange.value?.[1] || null
        }
        const res = await getMyWorkflowInstancesApi(query)
        instanceList.value = res.records || []
        total.value = res.total || 0
    } catch (error) {
        console.error('加载流程列表失败:', error)
    } finally {
        loading.value = false
    }
}

// ---------- 发起流程 ----------
const startDialogVisible = ref(false)
const startForm = ref({
    processKey: '',
    processName: '',
    title: '',
    businessKey: '',
    comment: ''
})

// 流程下拉来自流程目录表（wf_process），不再读 workflow_process 字典；
// 后端已过滤「停用」和「引擎未发布」的流程，选得到的一定发得起。
const processOptions = ref<WfProcessOptionVO[]>([])
const processKeyword = ref('')
const filteredProcessOptions = computed(() => {
    const keyword = processKeyword.value.trim().toLowerCase()
    if (!keyword) {
        return processOptions.value
    }
    return processOptions.value.filter(item =>
        item.processKey.toLowerCase().includes(keyword) || item.processName.toLowerCase().includes(keyword))
})

const currentProcess = computed(() =>
    processOptions.value.find(item => item.processKey === startForm.value.processKey))
const businessKeyRequired = computed(() => currentProcess.value?.businessKeyRequired === 'Y')

const filterProcessOptions = (keyword: string) => {
    processKeyword.value = keyword
}

const handleProcessChange = (value: string) => {
    if (!value) {
        processKeyword.value = ''
        startForm.value.processName = ''
        return
    }
    startForm.value.processName = processOptions.value.find(item => item.processKey === value)?.processName || ''
}

const openStartDialog = async () => {
    startForm.value = {
        processKey: '',
        processName: '',
        title: '',
        businessKey: '',
        comment: ''
    }
    processKeyword.value = ''
    if (processOptions.value.length === 0) {
        try {
            processOptions.value = await getProcessOptionsApi()
        } catch (error) {
            console.error('加载可发起流程失败:', error)
            showMessage('可发起流程加载失败', 'warning')
        }
    }
    startDialogVisible.value = true
}

const submitStart = async () => {
    if (!startForm.value.processKey.trim()) {
        showMessage('请选择流程标识', 'warning')
        return
    }
    if (!startForm.value.processName.trim()) {
        showMessage('流程名称未带出，请检查流程目录配置', 'warning')
        return
    }
    if (businessKeyRequired.value && !startForm.value.businessKey.trim()) {
        showMessage('该流程要求填写业务标识', 'warning')
        return
    }
    try {
        submitting.value = true
        await startWorkflowApi({
            processKey: startForm.value.processKey.trim(),
            processName: startForm.value.processName.trim(),
            title: startForm.value.title.trim() || undefined,
            businessKey: startForm.value.businessKey.trim() || undefined,
            comment: startForm.value.comment.trim() || undefined
        })
        startDialogVisible.value = false
        loadInstances()
    } catch (error) {
        console.error('发起流程失败:', error)
    } finally {
        submitting.value = false
    }
}

// ---------- 删除流程（仅限运行中且无人审核） ----------
const handleDelete = async (row: WfInstancesVO) => {
    try {
        await ElMessageBox.confirm(
            `确定删除「${row.title || row.processName}」吗？删除后将无法恢复。`,
            '删除确认',
            {
                type: 'warning',
                confirmButtonText: '确认删除',
                cancelButtonText: '取消',
                confirmButtonClass: 'el-button--danger'
            }
        )
    } catch {
        return
    }
    try {
        await deleteWorkflowInstanceApi(row.id)
        loadInstances()
    } catch (error) {
        console.error('删除流程失败:', error)
    }
}

// ---------- 流程跟踪 ----------
const traceVisible = ref(false)
const traceInstanceId = ref<string | undefined>(undefined)

const openTrace = (row: WfInstancesVO) => {
    traceInstanceId.value = row.id
    traceVisible.value = true
}

// ---------- 搜索与分页 ----------
const handlePageChange = (page: number) => {
    searchForm.value.pageNum = page
    loadInstances()
}

const handleSizeChange = (size: number) => {
    searchForm.value.pageSize = size
    loadInstances()
}

const handleSearch = () => {
    loadInstances()
}

const resetSearch = () => {
    searchForm.value.keyword = ''
    searchForm.value.status = null
    timeRange.value = getMonthRange()
    loadInstances()
}

onMounted(() => {
    loadInstances()
})
</script>

<style scoped>
.form-tip {
    font-size: var(--radish-font-xs);
    color: var(--radish-text-secondary);
    line-height: 1.5;
    margin-top: var(--radish-space-1);
}

.process-option {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: var(--radish-space-4);
}

.process-option-label {
    font-size: var(--radish-font-sm);
    color: var(--radish-text-secondary);
}
</style>
