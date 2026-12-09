<template>
  <div class="designer-page" @mouseup="endDrag">
    <!-- 左侧：流程目录 + 节点面板 -->
    <aside class="designer-side">
      <header class="side-head">
        <span class="side-title">流程目录</span>
        <el-button link :loading="loading" @click="loadProcesses">
          <el-icon><Refresh /></el-icon>
        </el-button>
      </header>

      <el-input
        v-model="keyword"
        class="side-search"
        size="small"
        clearable
        placeholder="搜索名称 / 编码"
      >
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>

      <div class="process-list">
        <button
          v-for="item in filteredList"
          :key="item.processKey"
          type="button"
          class="process-item"
          :class="{ 'is-active': item.processKey === currentKey }"
          @click="selectProcess(item)"
        >
          <span class="process-item__name">{{ item.processName }}</span>
          <span class="process-item__code">{{ item.processKey }}</span>
        </button>
        <el-empty v-if="!loading && filteredList.length === 0" description="暂无流程" :image-size="56" />
      </div>

      <div class="palette">
        <div class="palette-title">拖拽节点到画布</div>
        <div class="palette-grid">
          <div
            v-for="node in palette"
            :key="node.type"
            class="palette-item"
            draggable="true"
            :data-type="node.type"
            @dragstart="onPaletteDragStart(node.type, $event)"
          >
            <span class="palette-dot" :class="`dot-${node.type}`" />
            {{ node.label }}
          </div>
        </div>
      </div>
    </aside>

    <!-- 中间：画布 -->
    <section class="designer-canvas-wrap">
      <header class="toolbar">
        <div class="toolbar-left">
          <span class="toolbar-name">{{ currentProcess?.processName || '未选择流程' }}</span>
          <span v-if="currentProcess" class="toolbar-code">{{ currentProcess.processKey }}</span>
          <el-tag v-if="dirty" size="small" type="warning">未保存</el-tag>
        </div>
        <div class="toolbar-right">
          <el-radio-group v-model="mode" size="small">
            <el-radio-button value="select">选择</el-radio-button>
            <el-radio-button value="link">连线</el-radio-button>
          </el-radio-group>
          <el-button size="small" :disabled="!currentKey" @click="handleExportFile">导出</el-button>
          <el-button size="small" :disabled="!currentKey" @click="handleImportFile">导入</el-button>
          <el-button size="small" type="primary" :disabled="!currentKey" :loading="saving" @click="handleSave">
            保存
          </el-button>
          <el-button size="small" :disabled="!currentKey" :loading="publishing" @click="handlePublish">
            发布
          </el-button>
        </div>
      </header>

      <div ref="scrollRef" class="canvas-scroll" @dragover.prevent @drop="onDrop">
        <svg
          :width="canvasWidth"
          :height="canvasHeight"
          class="canvas-svg"
          @click="onCanvasClick"
        >
          <!-- 连线 -->
          <g v-for="edge in edges" :key="edge.id" class="edge-group">
            <path
              :d="edgePath(edge)"
              class="edge-path"
              :class="{ 'is-active': selectedType === 'edge' && selectedId === edge.id }"
              @click.stop="selectEdge(edge)"
            />
            <text v-if="edge.condition" :x="edgeLabel(edge).x" :y="edgeLabel(edge).y" class="edge-label">
              {{ edge.condition }}
            </text>
          </g>

          <!-- 节点 -->
          <g
            v-for="node in nodes"
            :key="node.id"
            class="node-group"
            :class="{ 'is-active': selectedType === 'node' && selectedId === node.id }"
            @mousedown.stop="startDrag(node, $event)"
            @click.stop="onNodeClick(node)"
          >
            <template v-if="isDiamond(node.type)">
              <polygon :points="diamondPoints(node)" :class="`node-shape shape-${node.type}`" />
            </template>
            <template v-else>
              <rect
                :x="node.pos.x"
                :y="node.pos.y"
                :width="NODE_W"
                :height="NODE_H"
                :rx="isPill(node.type) ? NODE_H / 2 : 8"
                :class="`node-shape shape-${node.type}`"
              />
            </template>
            <text
              :x="node.pos.x + NODE_W / 2"
              :y="node.pos.y + NODE_H / 2"
              class="node-text"
              text-anchor="middle"
              dominant-baseline="central"
            >{{ node.name }}</text>
          </g>
        </svg>

        <div v-if="!currentKey" class="canvas-empty">
          <el-empty description="从左侧选择一个流程开始设计" :image-size="96" />
        </div>
      </div>
    </section>

    <!-- 右侧：属性面板 -->
    <aside class="designer-props">
      <header class="props-head">属性</header>

      <div v-if="selectedType === 'node' && selectedNode" class="props-body">
        <el-form label-position="top" size="small">
          <el-form-item label="节点名称">
            <el-input v-model="selectedNode.name" @input="dirty = true" />
          </el-form-item>
          <el-form-item label="节点类型">
            <el-input :model-value="typeLabel(selectedNode.type)" disabled />
          </el-form-item>

          <template v-if="selectedNode.type === 'approval' || selectedNode.type === 'countersign'">
            <el-form-item label="办理人">
              <el-select v-model="selectedNode.config.assignee" clearable placeholder="未指定则按审批人序列" @change="dirty = true">
                <el-option label="发起人本人" value="initiator" />
                <el-option label="发起人部门负责人" value="deptLeader" />
                <el-option v-for="r in roleOptions" :key="r.id" :label="`角色：${r.name}`" :value="`role:${r.code}`" />
                <el-option v-for="u in userOptions" :key="u.id" :label="`用户：${u.nickname}`" :value="`user:${u.id}`" />
              </el-select>
            </el-form-item>
            <el-form-item v-if="selectedNode.type === 'countersign'" label="会签通过比例（%）">
              <el-input-number v-model="selectedNode.config.approveRatio" :min="1" :max="100" @change="dirty = true" />
            </el-form-item>
          </template>

          <el-form-item v-if="selectedNode.type === 'condition'" label="判断说明">
            <el-input v-model="selectedNode.config.note" type="textarea" :rows="2" @input="dirty = true" />
          </el-form-item>
        </el-form>

        <div v-if="selectedNode.type === 'parallel'" class="node-hint">
          <p>入边 {{ inDegree(selectedNode.id) }} 条 · 出边 {{ outDegree(selectedNode.id) }} 条</p>
          <p v-if="inDegree(selectedNode.id) > 1">
            入边大于 1，作为<b>汇聚点</b>：所有分支都到达后才会继续向下流转。
          </p>
          <p v-if="outDegree(selectedNode.id) > 1">
            出边大于 1，作为<b>分支点</b>：每条出边同时生成待办。
          </p>
          <p v-if="inDegree(selectedNode.id) <= 1 && outDegree(selectedNode.id) <= 1">
            当前只有一条入边和一条出边，该节点仅作占位，请连线形成分支。
          </p>
        </div>

        <el-button type="danger" plain size="small" class="props-del" :disabled="selectedNode.type === 'start' || selectedNode.type === 'end'" @click="removeSelectedNode">
          删除该节点
        </el-button>
      </div>

      <div v-else-if="selectedType === 'edge' && selectedEdge" class="props-body">
        <el-form label-position="top" size="small">
          <el-form-item label="流转条件">
            <el-input v-model="selectedEdge.condition" placeholder="如 amount > 5000" @input="dirty = true" />
          </el-form-item>
          <el-form-item label="默认分支（条件都不匹配时走这条）">
            <el-switch v-model="selectedEdge.defaultBranch" @change="dirty = true" />
          </el-form-item>
        </el-form>
        <el-button type="danger" plain size="small" class="props-del" @click="removeSelectedEdge">
          删除该连线
        </el-button>
      </div>

      <div v-else class="props-empty">
        点击画布上的节点或连线查看属性
      </div>
    </aside>

    <input ref="fileInputRef" type="file" accept=".json" class="hidden-file" @change="onFileChange" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Search } from '@element-plus/icons-vue'
import {
  getProcessesApi,
  getDesignerDslApi,
  saveDesignerDslApi,
  publishProcessApi,
  exportProcessDefApi
} from '@/api/process'
import { getRoleSelectApi } from '@/api/role'
import { getUserOptionsApi } from '@/api/user'
import type { WfProcessVO } from '@/types/process'

interface FlowNode {
  id: string
  type: string
  name: string
  pos: { x: number; y: number }
  config: Record<string, any>
}
interface FlowEdge {
  id: string
  from: string
  to: string
  condition?: string
  defaultBranch?: boolean
}
interface FlowDefinition {
  code: string
  name: string
  version: number
  category?: string
  formPath?: string
  nodes: FlowNode[]
  edges: FlowEdge[]
}

const NODE_W = 128
const NODE_H = 48
const PROCESS_PAGE_SIZE = 200

const palette = [
  { type: 'start', label: '开始' },
  { type: 'approval', label: '审批' },
  { type: 'condition', label: '条件' },
  { type: 'countersign', label: '会签' },
  { type: 'parallel', label: '并行/汇聚' },
  { type: 'end', label: '结束' }
]

const loading = ref(false)
const saving = ref(false)
const publishing = ref(false)
const list = ref<WfProcessVO[]>([])
const keyword = ref('')
const currentKey = ref('')
const currentProcess = computed(() => list.value.find((i) => i.processKey === currentKey.value) ?? null)

const nodes = ref<FlowNode[]>([])
const edges = ref<FlowEdge[]>([])
const canvasWidth = ref(1600)
const canvasHeight = ref(1000)
const scrollRef = ref<HTMLElement | null>(null)
const fileInputRef = ref<HTMLInputElement | null>(null)

const mode = ref<'select' | 'link'>('select')
const selectedType = ref<'node' | 'edge' | null>(null)
const selectedId = ref('')
const dirty = ref(false)

const roleOptions = ref<{ id: string; code: string; name: string }[]>([])
const userOptions = ref<{ id: string; nickname: string }[]>([])

const selectedNode = computed(() =>
  selectedType.value === 'node' ? nodes.value.find((n) => n.id === selectedId.value) ?? null : null
)
const selectedEdge = computed(() =>
  selectedType.value === 'edge' ? edges.value.find((e) => e.id === selectedId.value) ?? null : null
)

const filteredList = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter(
    (i) => i.processName.toLowerCase().includes(kw) || i.processKey.toLowerCase().includes(kw)
  )
})

/* ---------- 加载 ---------- */
async function loadProcesses() {
  loading.value = true
  try {
    const data = await getProcessesApi({
      pageNum: 1,
      pageSize: PROCESS_PAGE_SIZE,
      keyword: '',
      category: null,
      status: null
    })
    list.value = data.records
    if (!list.value.some((i) => i.processKey === currentKey.value) && list.value.length > 0) {
      await selectProcess(list.value[0])
    }
  } finally {
    loading.value = false
  }
}

async function selectProcess(item: WfProcessVO) {
  if (item.processKey === currentKey.value && nodes.value.length > 0) return
  if (dirty.value && currentKey.value) {
    try {
      await ElMessageBox.confirm('当前流程有未保存的改动，切换将丢失，是否继续？', '提示', { type: 'warning' })
    } catch {
      return
    }
  }
  currentKey.value = item.processKey
  clearSelection()
  try {
    const { designerDsl } = await getDesignerDslApi(item.processKey)
    const dsl = typeof designerDsl === 'string' ? JSON.parse(designerDsl) : designerDsl
    applyDsl(dsl)
    dirty.value = false
  } catch {
    nodes.value = []
    edges.value = []
  }
}

function applyDsl(dsl: FlowDefinition) {
  nodes.value = (dsl.nodes || []).map((n) => ({
    id: n.id,
    type: n.type,
    name: n.name,
    pos: { x: n.pos?.x ?? 80, y: n.pos?.y ?? 160 },
    config: { ...(n.config || {}) }
  }))
  edges.value = (dsl.edges || []).map((e) => ({
    id: e.id,
    from: e.from,
    to: e.to,
    condition: e.condition || '',
    defaultBranch: e.defaultBranch || false
  }))
  recalcCanvas()
}

function recalcCanvas() {
  let maxX = 1200
  let maxY = 700
  nodes.value.forEach((n) => {
    maxX = Math.max(maxX, n.pos.x + 300)
    maxY = Math.max(maxY, n.pos.y + 200)
  })
  canvasWidth.value = maxX
  canvasHeight.value = maxY
}

/* ---------- 拖拽新增节点 ---------- */
function onPaletteDragStart(type: string, e: DragEvent) {
  e.dataTransfer?.setData('node-type', type)
}

function onDrop(e: DragEvent) {
  const type = e.dataTransfer?.getData('node-type')
  if (!type || !currentKey.value) return
  const pos = canvasPoint(e)
  nodes.value.push({
    id: genId('n'),
    type,
    name: defaultNodeName(type),
    pos,
    config: {}
  })
  dirty.value = true
  recalcCanvas()
}

function defaultNodeName(type: string) {
  const map: Record<string, string> = {
    start: '开始',
    approval: '审批',
    condition: '条件',
    countersign: '会签',
    parallel: '并行',
    end: '结束'
  }
  return map[type] || type
}

/** 入边数：大于 1 的并行网关即汇聚点 */
function inDegree(nodeId: string) {
  return edges.value.filter((e) => e.to === nodeId).length
}

/** 出边数：大于 1 的并行网关即分支点 */
function outDegree(nodeId: string) {
  return edges.value.filter((e) => e.from === nodeId).length
}

/* ---------- 节点拖拽移动 ---------- */
let dragState: { node: FlowNode; offsetX: number; offsetY: number } | null = null

function startDrag(node: FlowNode, e: MouseEvent) {
  if (mode.value === 'link') return
  selectNode(node)
  const p = canvasPoint(e)
  dragState = { node, offsetX: p.x - node.pos.x, offsetY: p.y - node.pos.y }
  window.addEventListener('mousemove', onDragMove)
}

function onDragMove(e: MouseEvent) {
  if (!dragState) return
  const p = canvasPoint(e)
  dragState.node.pos.x = Math.max(0, p.x - dragState.offsetX)
  dragState.node.pos.y = Math.max(0, p.y - dragState.offsetY)
  dirty.value = true
}

function endDrag() {
  if (dragState) {
    dragState = null
    window.removeEventListener('mousemove', onDragMove)
    recalcCanvas()
  }
}

function canvasPoint(e: MouseEvent): { x: number; y: number } {
  const svg = scrollRef.value?.querySelector('svg')
  if (!svg) return { x: e.offsetX, y: e.offsetY }
  const rect = svg.getBoundingClientRect()
  return { x: e.clientX - rect.left, y: e.clientY - rect.top }
}

/* ---------- 选择 / 连线 ---------- */
function selectNode(node: FlowNode) {
  selectedType.value = 'node'
  selectedId.value = node.id
  mode.value = 'select'
}

function selectEdge(edge: FlowEdge) {
  selectedType.value = 'edge'
  selectedId.value = edge.id
}

function clearSelection() {
  selectedType.value = null
  selectedId.value = ''
}

const pendingFrom = ref<FlowNode | null>(null)

function onNodeClick(node: FlowNode) {
  if (mode.value === 'link') {
    if (!pendingFrom.value) {
      pendingFrom.value = node
    } else {
      if (pendingFrom.value.id !== node.id) {
        addEdge(pendingFrom.value.id, node.id)
      }
      pendingFrom.value = null
      mode.value = 'select'
    }
    return
  }
  selectNode(node)
}

function addEdge(from: string, to: string) {
  const exists = edges.value.some((e) => e.from === from && e.to === to)
  if (exists) {
    ElMessage.warning('连线已存在')
    return
  }
  edges.value.push({ id: genId('e'), from, to, condition: '', defaultBranch: false })
  dirty.value = true
}

function onCanvasClick() {
  if (mode.value === 'link') {
    pendingFrom.value = null
    return
  }
  clearSelection()
}

/* ---------- 删除 ---------- */
function removeSelectedNode() {
  if (!selectedNode.value) return
  const id = selectedNode.value.id
  nodes.value = nodes.value.filter((n) => n.id !== id)
  edges.value = edges.value.filter((e) => e.from !== id && e.to !== id)
  clearSelection()
  dirty.value = true
}

function removeSelectedEdge() {
  if (!selectedEdge.value) return
  edges.value = edges.value.filter((e) => e.id !== selectedEdge.value!.id)
  clearSelection()
  dirty.value = true
}

/* ---------- 渲染辅助 ---------- */
function isDiamond(type: string) {
  return type === 'condition' || type === 'parallel'
}
function isPill(type: string) {
  return type === 'start' || type === 'end'
}
function diamondPoints(node: FlowNode) {
  const { x, y } = node.pos
  const cx = x + NODE_W / 2
  const cy = y + NODE_H / 2
  return `${cx},${y - 8} ${x + NODE_W + 8},${cy} ${cx},${y + NODE_H + 8} ${x - 8},${cy}`
}
function edgePath(edge: FlowEdge) {
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return ''
  const x1 = from.pos.x + NODE_W
  const y1 = from.pos.y + NODE_H / 2
  const x2 = to.pos.x
  const y2 = to.pos.y + NODE_H / 2
  const mx = (x1 + x2) / 2
  return `M ${x1} ${y1} C ${mx} ${y1}, ${mx} ${y2}, ${x2} ${y2}`
}
function edgeLabel(edge: FlowEdge) {
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return { x: 0, y: 0 }
  return {
    x: (from.pos.x + NODE_W + to.pos.x) / 2,
    y: (from.pos.y + to.pos.y) / 2 + NODE_H / 2 - 8
  }
}

/* ---------- 保存 / 发布 / 导入导出 ---------- */
function buildDsl(): FlowDefinition {
  return {
    code: currentKey.value,
    name: currentProcess.value?.processName || currentKey.value,
    version: 0,
    nodes: nodes.value,
    edges: edges.value
  }
}

async function handleSave() {
  if (!currentKey.value) return
  saving.value = true
  try {
    await saveDesignerDslApi({
      processKey: currentKey.value,
      definitionJson: JSON.stringify(buildDsl())
    })
    dirty.value = false
  } finally {
    saving.value = false
  }
}

async function handlePublish() {
  if (!currentKey.value) return
  if (dirty.value) {
    ElMessage.warning('有未保存的改动，请先保存再发布')
    return
  }
  publishing.value = true
  try {
    await publishProcessApi(currentKey.value)
    await loadProcesses()
  } finally {
    publishing.value = false
  }
}

async function handleExportFile() {
  if (!currentKey.value) return
  try {
    const json = await exportProcessDefApi(currentKey.value)
    const blob = new Blob([json], { type: 'application/json' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `${currentKey.value}.json`
    a.click()
    URL.revokeObjectURL(url)
  } catch {
    ElMessage.error('导出失败')
  }
}

function handleImportFile() {
  fileInputRef.value?.click()
}

function onFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    try {
      const dsl = JSON.parse(String(reader.result))
      applyDsl(dsl)
      dirty.value = true
      ElMessage.success('已导入，请检查后保存')
    } catch {
      ElMessage.error('JSON 解析失败')
    }
  }
  reader.readAsText(file)
  input.value = ''
}

/* ---------- 工具 ---------- */
let seq = 0
function genId(prefix: string) {
  seq += 1
  return `${prefix}_${Date.now().toString(36)}_${seq}`
}

function typeLabel(type: string) {
  return palette.find((p) => p.type === type)?.label || type
}

async function loadOptions() {
  try {
    const roles = await getRoleSelectApi()
    roleOptions.value = (roles || []).map((r: any) => ({ id: String(r.id), code: r.code, name: r.name }))
  } catch {
    roleOptions.value = []
  }
  try {
    const users = await getUserOptionsApi()
    userOptions.value = (users || []).map((u: any) => ({
      id: String(u.id),
      nickname: u.nickname || u.username
    }))
  } catch {
    userOptions.value = []
  }
}

onMounted(() => {
  loadProcesses()
  loadOptions()
})
</script>

<style scoped>
.designer-page {
  display: flex;
  gap: var(--radish-space-3);
  height: 100%;
  min-height: 0;
}

/* ---------- 左侧 ---------- */
.designer-side {
  display: flex;
  flex-direction: column;
  flex: 0 0 230px;
  min-height: 0;
  padding: var(--radish-space-3);
  gap: var(--radish-space-2);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.side-title {
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-text-primary);
}

.process-list {
  flex: 1 1 auto;
  min-height: 80px;
  overflow-y: auto;
}

.process-item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  width: 100%;
  padding: var(--radish-space-2);
  margin-bottom: var(--radish-space-1);
  text-align: left;
  cursor: pointer;
  background: transparent;
  border: 1px solid transparent;
  border-left: 2px solid transparent;
  border-radius: var(--radish-radius-sm);
}

.process-item:hover {
  background: var(--radish-fill);
}

.process-item.is-active {
  background: var(--radish-primary-light-9);
  border-left-color: var(--radish-primary);
}

.process-item__name {
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-text-primary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.process-item__code {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.palette {
  flex: 0 0 auto;
  padding-top: var(--radish-space-2);
  border-top: 1px solid var(--radish-border-light);
}

.palette-title {
  margin-bottom: var(--radish-space-2);
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.palette-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--radish-space-1);
}

.palette-item {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 8px;
  font-size: var(--radish-font-xs);
  color: var(--radish-text-regular);
  cursor: grab;
  background: var(--radish-fill);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-sm);
  user-select: none;
}

.palette-item:active {
  cursor: grabbing;
}

.palette-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}
.dot-start { background: var(--radish-success); }
.dot-end { background: var(--radish-danger); }
.dot-approval { background: var(--radish-primary); }
.dot-condition { background: var(--radish-warning); }
.dot-countersign { background: var(--radish-deco-purple); }
.dot-parallel { background: var(--radish-info); }

/* ---------- 画布 ---------- */
.designer-canvas-wrap {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
  gap: var(--radish-space-2);
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--radish-space-3);
  flex: 0 0 auto;
  padding: var(--radish-space-2) var(--radish-space-3);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  min-width: 0;
}

.toolbar-name {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-text-primary);
}

.toolbar-code {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  flex: 0 0 auto;
}

.canvas-scroll {
  position: relative;
  flex: 1;
  min-height: 0;
  overflow: auto;
  background-color: var(--radish-bg-page);
  background-image: radial-gradient(var(--radish-border) 1px, transparent 1px);
  background-size: 16px 16px;
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
}

.canvas-svg {
  display: block;
}

.canvas-empty {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.node-group {
  cursor: move;
}

.node-shape {
  stroke-width: 1.5;
  transition: filter var(--radish-transition);
}
.shape-start { fill: var(--radish-success-light); stroke: var(--radish-success); }
.shape-end { fill: var(--radish-danger-light); stroke: var(--radish-danger); }
.shape-approval { fill: var(--radish-primary-light-8); stroke: var(--radish-primary); }
.shape-condition { fill: var(--radish-warning-light, var(--radish-fill)); stroke: var(--radish-warning); }
.shape-countersign { fill: var(--radish-fill); stroke: var(--radish-deco-purple); }
.shape-parallel { fill: var(--radish-fill); stroke: var(--radish-info); }

.node-group.is-active .node-shape {
  stroke-width: 2.5;
  filter: drop-shadow(0 0 4px var(--radish-primary-light-5));
}

.node-text {
  font-size: var(--radish-font-sm);
  fill: var(--radish-text-primary);
  pointer-events: none;
  user-select: none;
}

.edge-path {
  fill: none;
  stroke: var(--radish-text-placeholder);
  stroke-width: 1.5;
  cursor: pointer;
}

.edge-path:hover,
.edge-path.is-active {
  stroke: var(--radish-primary);
  stroke-width: 2;
}

.edge-path.temp {
  stroke-dasharray: 4 3;
  pointer-events: none;
}

.edge-label {
  font-size: var(--radish-font-xs);
  fill: var(--radish-text-secondary);
  text-anchor: middle;
}

/* ---------- 右侧 ---------- */
.designer-props {
  display: flex;
  flex-direction: column;
  flex: 0 0 260px;
  min-height: 0;
  padding: var(--radish-space-3);
  gap: var(--radish-space-2);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
}

.props-head {
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-text-primary);
}

.props-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
}

.props-del {
  width: 100%;
  margin-top: var(--radish-space-2);
}

.node-hint {
  margin-top: var(--radish-space-2);
  padding: var(--radish-space-2);
  border-radius: var(--radish-radius-sm);
  background: var(--radish-fill);
  font-size: var(--radish-font-xs);
  line-height: 1.6;
  color: var(--radish-text-regular);
}

.node-hint p {
  margin: 0;
}

.node-hint p + p {
  margin-top: 4px;
}

.props-empty {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--radish-space-4);
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  text-align: center;
}

.hidden-file {
  display: none;
}
</style>
