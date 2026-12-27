<template>
  <div class="container history-page">
    <!-- 顶部工具栏：搜索 + 最后消息时间范围 + 新建对话 -->
    <div class="history-toolbar">
      <div class="toolbar-filters">
        <el-input
          v-model="keywordInput"
          placeholder="搜索对话标题"
          clearable
          class="search-input"
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-date-picker
          v-model="timeRange"
          type="datetimerange"
          range-separator="至"
          start-placeholder="最后消息开始"
          end-placeholder="最后消息结束"
          value-format="YYYY-MM-DD HH:mm:ss"
          class="time-range"
          @change="handleSearch"
        />
        <el-button type="primary" @click="handleSearch">查询</el-button>
        <el-button @click="resetSearch">重置</el-button>
      </div>
      <el-button type="primary" class="create-btn" @click="createDialogue">
        <el-icon class="btn-icon"><Plus /></el-icon>
        <span>新建对话</span>
      </el-button>
    </div>

    <!-- 历史对话列表 -->
    <div class="history-list" v-loading="loading && dialogueList.length > 0">
      <template v-if="dialogueList.length > 0">
        <div
          v-for="item in dialogueList"
          :key="item.id"
          class="history-item"
          @click="goToDetail(item.id)"
        >
          <div class="item-main">
            <div class="item-title">
              <span v-if="item.topFlag === 1" class="top-badge">置顶</span>
              <span class="title-text">{{ item.title || DIALOGUE_DEFAULT_TITLE }}</span>
            </div>
            <div class="item-summary">{{ summaryText(item.lastMessagePreview) }}</div>
            <div class="item-meta">
              <span :title="item.lastMessageTime || item.createTime">
                {{ formatTime(item.lastMessageTime || item.createTime) }}
              </span>
              <span class="meta-sep">·</span>
              <span>{{ item.messageCount ?? 0 }} 条消息</span>
            </div>
          </div>
          <div class="item-actions" @click.stop>
            <el-tooltip :content="item.topFlag === 1 ? '取消置顶' : '置顶'" placement="top">
              <el-button
                text
                circle
                class="action-btn"
                :class="{ 'top-active': item.topFlag === 1 }"
                @click.stop="toggleTop(item)"
              >
                <el-icon><Top /></el-icon>
              </el-button>
            </el-tooltip>
            <el-tooltip content="重命名" placement="top">
              <el-button text circle class="action-btn" @click.stop="renameCard(item.id)">
                <el-icon><EditPen /></el-icon>
              </el-button>
            </el-tooltip>
            <el-popconfirm
              title="确认删除该对话吗？删除后聊天记录无法恢复"
              width="260"
              confirm-button-text="确认"
              cancel-button-text="取消"
              @confirm="deleteCard(item)"
            >
              <template #reference>
                <el-button text circle class="action-btn delete-btn" @click.stop>
                  <el-icon><Delete /></el-icon>
                </el-button>
              </template>
            </el-popconfirm>
          </div>
        </div>
      </template>
      <div v-else-if="!loading" class="history-empty">
        <el-empty
          :description="hasFilter ? '没有找到匹配的对话' : '还没有历史对话'"
          :image-size="80"
        >
          <el-button v-if="!hasFilter" type="primary" @click="createDialogue">开始新对话</el-button>
        </el-empty>
      </div>
    </div>

    <!-- 分页 -->
    <div class="history-pagination">
      <el-pagination
        :current-page="searchForm.pageNum"
        :page-size="searchForm.pageSize"
        :total="total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        @current-change="handlePageChange"
        @size-change="handleSizeChange"
      />
    </div>
  </div>

  <answer-form-dialog
    v-model:visible="renameVisible"
    v-if="renameVisible"
    :on-submit="handleRenameSubmit"
    :dialog-id="dialogId"
  />
</template>

<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import dayjs from 'dayjs'
import { Delete, EditPen, Plus, Search, Top } from '@element-plus/icons-vue'
import {
  deleteDialogueApi,
  getDialogueHistoriesApi,
  renameApi,
  updateDialogueTopApi
} from '@/api/dialogueHistory'
import { DIALOGUE_DEFAULT_TITLE } from '@/config/systemConfig'
import type { GetDialoguesDTO, GetDialoguesVO, RenameDTO } from '@/types/dialogueHistory'
import AnswerFormDialog from './component/AnswerFormDialog.vue'

const router = useRouter()
const dialogueList = ref<GetDialoguesVO[]>([])
const total = ref(0)
const loading = ref(false)
const keywordInput = ref('')
// 最后消息时间范围：[开始时间, 结束时间]；清空后为 null
const timeRange = ref<[string, string] | null>(null)
const renameVisible = ref(false)
const dialogId = ref<string | null>(null)
// 请求序号：连续查询/翻页时只应用最后一次请求的结果，避免旧响应覆盖新列表
let requestSeq = 0

const searchForm = ref<GetDialoguesDTO>({
  pageNum: 1,
  pageSize: 10,
  keyword: null,
  lastMessageStartTime: null,
  lastMessageEndTime: null
})
const hasFilter = computed(() => !!searchForm.value.keyword
  || !!searchForm.value.lastMessageStartTime
  || !!searchForm.value.lastMessageEndTime)

// 摘要清洗：后端新数据已清洗，这里兜底历史数据里的 Markdown/代码块语法
const summaryText = (content?: string | null): string => {
  if (!content) return '暂无对话内容'
  const text = content
    .replace(/```[\s\S]*?```/g, ' [代码块] ')
    .replace(/!\[[^\]]*\]\([^)]*\)/g, ' [图片] ')
    .replace(/\[([^\]]*)\]\([^)]*\)/g, '$1')
    .replace(/[#>*`~|]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return text || '暂无对话内容'
}

// 最后消息时间展示：今天/昨天显示时分，今年显示月日时分，跨年显示完整日期
const formatTime = (time?: string | null): string => {
  if (!time) return '暂无消息'
  const target = dayjs(time)
  if (!target.isValid()) return time
  const now = dayjs()
  if (target.isSame(now, 'day')) return `今天 ${target.format('HH:mm')}`
  if (target.isSame(now.subtract(1, 'day'), 'day')) return `昨天 ${target.format('HH:mm')}`
  if (target.isSame(now, 'year')) return target.format('MM-DD HH:mm')
  return target.format('YYYY-MM-DD HH:mm')
}

const loadList = async () => {
  const seq = ++requestSeq
  loading.value = true
  try {
    const res = await getDialogueHistoriesApi({
      pageNum: searchForm.value.pageNum,
      pageSize: searchForm.value.pageSize,
      keyword: searchForm.value.keyword,
      lastMessageStartTime: searchForm.value.lastMessageStartTime,
      lastMessageEndTime: searchForm.value.lastMessageEndTime
    })
    if (seq !== requestSeq) return
    dialogueList.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    if (seq === requestSeq) {
      console.error('加载历史对话失败:', error)
    }
  } finally {
    if (seq === requestSeq) {
      loading.value = false
    }
  }
}

// 查询：筛选条件变化时回到第 1 页
const handleSearch = () => {
  searchForm.value.keyword = keywordInput.value.trim() || null
  searchForm.value.lastMessageStartTime = timeRange.value?.[0] || null
  searchForm.value.lastMessageEndTime = timeRange.value?.[1] || null
  searchForm.value.pageNum = 1
  void loadList()
}

const resetSearch = () => {
  keywordInput.value = ''
  timeRange.value = null
  handleSearch()
}

// 置顶/取消置顶
const toggleTop = async (row: GetDialoguesVO) => {
  const nextTopFlag = row.topFlag === 1 ? 0 : 1
  try {
    await updateDialogueTopApi({ id: row.id, topFlag: nextTopFlag })
    // 置顶后该会话排到最前，回到第 1 页便于看到结果
    if (nextTopFlag === 1) {
      searchForm.value.pageNum = 1
    }
    await loadList()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

// 打开重命名对话框
const renameCard = (id: string) => {
  dialogId.value = id
  renameVisible.value = true
}

// 提交重命名
const handleRenameSubmit = async (formData: RenameDTO) => {
  try {
    await renameApi(formData)
    renameVisible.value = false
    await loadList()
  } catch {
    // 失败时不关闭弹窗，错误提示由请求拦截器统一处理
  }
}

// 删除（弹窗内已有二次确认）
const deleteCard = async (row: GetDialoguesVO) => {
  try {
    await deleteDialogueApi(row.id)
    // 删除当前页最后一条时回退到上一页，避免停在空白页
    if (dialogueList.value.length === 1 && searchForm.value.pageNum > 1) {
      searchForm.value.pageNum -= 1
    }
    await loadList()
  } catch {
    // 错误提示由请求拦截器统一处理
  }
}

const handlePageChange = (val: number) => {
  searchForm.value.pageNum = val
  void loadList()
}

const handleSizeChange = (val: number) => {
  searchForm.value.pageSize = val
  searchForm.value.pageNum = 1
  void loadList()
}

const goToDetail = (id: string) => {
  router.push({ path: '/dialog', query: { dialogueId: id } })
}

const createDialogue = () => {
  router.push({ path: '/dialog' })
}

onMounted(() => {
  void loadList()
})
</script>

<style scoped>
.history-page {
  gap: var(--radish-space-3);
}

/* 顶部工具栏 */
.history-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: var(--radish-space-3);
  flex-shrink: 0;
  padding: var(--radish-space-3) var(--radish-space-4);
  background: var(--radish-bg-card);
  border-radius: var(--radish-radius);
  box-shadow: var(--radish-shadow-card);
}

.toolbar-filters {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: var(--radish-space-2);
  flex: 1;
  min-width: 0;
}

.search-input {
  width: 240px;
}

.time-range {
  width: 360px;
}

.create-btn {
  flex-shrink: 0;
}

.btn-icon {
  margin-right: var(--radish-space-1);
}

/* 列表容器 */
.history-list {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  background: var(--radish-bg-card);
  border-radius: var(--radish-radius);
  box-shadow: var(--radish-shadow-card);
}

.history-list::-webkit-scrollbar {
  width: 6px;
}

.history-list::-webkit-scrollbar-thumb {
  background: var(--radish-scrollbar);
  border-radius: var(--radish-radius-sm);
}

.history-list::-webkit-scrollbar-thumb:hover {
  background: var(--radish-scrollbar-hover);
}

.history-item {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--radish-space-4);
  padding: var(--radish-space-3) var(--radish-space-4);
  border-bottom: 1px solid var(--radish-border-light);
  cursor: pointer;
  transition: background-color var(--radish-transition);
}

.history-item:last-child {
  border-bottom: none;
}

.history-item:hover {
  background: var(--radish-fill);
}

.item-main {
  flex: 1;
  min-width: 0;
}

.item-title {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  min-width: 0;
}

.title-text {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-text-primary);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  min-width: 0;
}

.top-badge {
  flex-shrink: 0;
  padding: 0 var(--radish-space-2);
  font-size: var(--radish-font-xs);
  line-height: 18px;
  color: var(--radish-primary);
  background: var(--radish-primary-light-9);
  border-radius: var(--radish-radius-sm);
}

.item-summary {
  margin-top: var(--radish-space-1);
  font-size: var(--radish-font-sm);
  line-height: 1.6;
  color: var(--radish-text-regular);
  word-break: break-word;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.item-meta {
  display: flex;
  align-items: center;
  gap: var(--radish-space-1);
  margin-top: var(--radish-space-2);
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.meta-sep {
  opacity: 0.6;
}

/* 操作区：悬停显示，减少列表噪音 */
.item-actions {
  display: flex;
  align-items: center;
  gap: var(--radish-space-1);
  flex-shrink: 0;
  opacity: 0;
  transition: opacity var(--radish-transition);
}

.history-item:hover .item-actions,
.history-item:focus-within .item-actions {
  opacity: 1;
}

@media (hover: none) {
  .item-actions {
    opacity: 1;
  }
}

.action-btn {
  color: var(--radish-text-secondary);
}

.action-btn:hover {
  color: var(--radish-primary);
  background: var(--radish-primary-light-9);
}

.action-btn.top-active,
.action-btn.top-active:hover {
  color: var(--radish-primary);
  background: var(--radish-primary-light-9);
}

.delete-btn:hover {
  color: var(--radish-danger);
  background: var(--radish-danger-light);
}

.history-empty {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  min-height: 240px;
}

/* 分页 */
.history-pagination {
  display: flex;
  justify-content: flex-end;
  flex-shrink: 0;
}

@media (max-width: 768px) {
  .toolbar-filters {
    flex: 1 1 100%;
  }

  .search-input {
    flex: 1;
    width: auto;
    min-width: 160px;
  }

  .time-range {
    width: 100%;
  }
}
</style>
