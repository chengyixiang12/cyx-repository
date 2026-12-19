<template>
  <div class="designer-page" @mouseup="endDrag">
    <!-- 左侧：流程目录 + 节点面板 -->
    <aside class="designer-side" :class="{ 'is-collapsed': sideCollapsed }">
      <header class="side-head">
        <span class="side-title">流程目录</span>
        <div class="side-actions">
          <el-button class="side-refresh" link :loading="loading" @click="loadProcesses">
            <el-icon><Refresh /></el-icon>
          </el-button>
          <el-tooltip :content="sideCollapsed ? '展开流程目录' : '收起流程目录'" placement="right">
            <button
              type="button"
              class="panel-toggle"
              :aria-label="sideCollapsed ? '展开流程目录' : '收起流程目录'"
              :aria-expanded="!sideCollapsed"
              @click="sideCollapsed = !sideCollapsed"
            >
              <el-icon>
                <ArrowRight v-if="sideCollapsed" />
                <ArrowLeft v-else />
              </el-icon>
            </button>
          </el-tooltip>
        </div>
      </header>

      <!-- 收起态：竖排标题可点开；节点图标保留，可直接拖到画布，省去展开再拖 -->
      <div v-if="sideCollapsed" class="panel-rail">
        <button type="button" class="panel-rail-head" @click="sideCollapsed = false">
          <span class="panel-rail-text">流程目录</span>
        </button>
        <div class="rail-palette">
          <el-tooltip
            v-for="node in palette"
            :key="node.type"
            :content="`拖拽添加「${node.label}」`"
            placement="right"
          >
            <div
              class="rail-palette-item"
              draggable="true"
              :data-type="node.type"
              :style="{ '--node-color': nodeMeta(node.type).color }"
              @dragstart="onPaletteDragStart(node.type, $event)"
            >
              <NodeGlyph :type="node.type" />
            </div>
          </el-tooltip>
        </div>
      </div>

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
            :style="{ '--node-color': nodeMeta(node.type).color }"
            @dragstart="onPaletteDragStart(node.type, $event)"
          >
            <span class="palette-icon">
              <NodeGlyph :type="node.type" />
            </span>
            <span class="palette-label">{{ node.label }}</span>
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
          <el-button size="small" type="primary" :disabled="!currentKey || saving" :loading="saving" @click="handleSave">
            保存
          </el-button>
          <el-button size="small" :disabled="!currentKey || publishing" :loading="publishing" @click="handlePublish">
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
          <defs>
            <marker
              id="edge-arrow"
              viewBox="0 0 10 10"
              refX="9"
              refY="5"
              markerWidth="7"
              markerHeight="7"
              orient="auto-start-reverse"
            >
              <path d="M0 0L10 5L0 10z" class="edge-arrow" />
            </marker>
          </defs>

          <!-- 连线 -->
          <g v-for="edge in edges" :key="edge.id" class="edge-group">
            <path
              :d="edgePath(edge)"
              class="edge-path"
              :class="{ 'is-active': selectedType === 'edge' && selectedId === edge.id }"
              marker-end="url(#edge-arrow)"
              @click.stop="selectEdge(edge)"
            />
            <text v-if="edge.condition" :x="edgeLabel(edge).x" :y="edgeLabel(edge).y" class="edge-label">
              {{ edge.condition }}
            </text>
          </g>

          <!-- 节点：按 BPMN 图形语言渲染（事件=圆 / 任务=圆角矩形 / 网关=菱形） -->
          <g
            v-for="node in nodes"
            :key="node.id"
            class="node-group"
            :class="{
              'is-active': selectedType === 'node' && selectedId === node.id,
              'is-link-source': pendingFrom?.id === node.id
            }"
            :style="{ '--node-color': nodeMeta(node.type).color }"
            @mousedown.stop="startDrag(node, $event)"
            @click.stop="onNodeClick(node)"
          >
            <!-- 开始/结束事件：细圈 / 粗圈 -->
            <template v-if="isEvent(node.type)">
              <circle
                class="node-event"
                :class="`event-${node.type}`"
                :cx="nodeCenter(node).x"
                :cy="nodeCenter(node).y"
                :r="EVENT_SIZE / 2"
              />
            </template>

            <!-- 排他网关(X) / 并行网关(+) -->
            <template v-else-if="isGateway(node.type)">
              <polygon class="node-gateway" :points="gatewayPoints(node)" />
              <path
                class="gateway-symbol"
                :d="gatewaySymbol(node.type)"
                :transform="gatewaySymbolTransform(node)"
              />
            </template>

            <!-- 用户任务：圆角矩形 + 左上角用户图标；会签额外带多实例标记 -->
            <template v-else>
              <rect
                class="node-task"
                :x="node.pos.x"
                :y="node.pos.y"
                :width="NODE_W"
                :height="NODE_H"
                :rx="NODE_RADIUS"
              />
              <path class="node-task-icon" :d="USER_TASK_ICON" :transform="taskIconTransform(node)" />
              <path v-if="node.type === 'countersign'" class="node-mi" :d="multiInstanceMarker(node)" />
            </template>

            <!-- 名称：任务写在框内居中，事件/网关写在图形下方 -->
            <text
              v-if="isTaskNode(node.type)"
              class="node-task-title"
              :x="nodeCenter(node).x"
              :y="nodeCenter(node).y + 5"
            >
              {{ elide(node.name, 7) }}
              <title>{{ node.name }}</title>
            </text>
            <text
              v-else
              class="node-caption"
              :x="nodeCenter(node).x"
              :y="captionY(node)"
            >
              {{ elide(node.name, 8) }}
              <title>{{ node.name }}</title>
            </text>

            <!-- 连接锚点：BPMN 图形不常驻端口，hover 时才显形 -->
            <circle class="node-port" :cx="node.pos.x" :cy="nodeCenter(node).y" r="4" />
            <circle class="node-port" :cx="node.pos.x + nodeSize(node).w" :cy="nodeCenter(node).y" r="4" />
          </g>
        </svg>

        <div v-if="!currentKey" class="canvas-empty">
          <el-empty description="从左侧选择一个流程开始设计" :image-size="96" />
        </div>
      </div>
    </section>

    <!-- 右侧：属性面板 -->
    <aside class="designer-props" :class="{ 'is-collapsed': propsCollapsed }">
      <header class="props-head">
        <span class="props-title">属性</span>
        <el-tooltip :content="propsCollapsed ? '展开属性面板' : '收起属性面板'" placement="left">
          <button
            type="button"
            class="panel-toggle"
            :aria-label="propsCollapsed ? '展开属性面板' : '收起属性面板'"
            :aria-expanded="!propsCollapsed"
            @click="propsCollapsed = !propsCollapsed"
          >
            <el-icon>
              <ArrowLeft v-if="propsCollapsed" />
              <ArrowRight v-else />
            </el-icon>
          </button>
        </el-tooltip>
      </header>

      <!-- 收起态：竖排标题，点击整条侧栏即可展开 -->
      <button v-if="propsCollapsed" type="button" class="panel-rail panel-rail--action" @click="propsCollapsed = false">
        <span class="panel-rail-text">属性</span>
        <span v-if="selectedType !== null" class="panel-rail-dot" />
      </button>

      <div v-if="selectedType === 'node' && selectedNode" class="props-body">
        <el-form label-position="top" size="small">
          <el-form-item label="节点名称">
            <el-input v-model="selectedNode.name" @input="dirty = true" />
          </el-form-item>
          <el-form-item label="节点类型">
            <el-input :model-value="typeLabel(selectedNode.type)" disabled />
          </el-form-item>

          <template v-if="selectedNode.type === 'approval' || selectedNode.type === 'countersign'">
            <el-form-item label="办理角色">
              <el-select
                :model-value="roleFilterValue"
                clearable
                filterable
                placeholder="不限制角色（可接着选任意用户）"
                @change="onAssigneeRoleChange"
              >
                <el-option label="发起人本人" value="initiator" />
                <el-option label="发起人部门负责人" value="deptLeader" />
                <el-option v-for="r in roleOptions" :key="r.id" :label="`角色：${r.name}`" :value="r.code" />
              </el-select>
            </el-form-item>
            <el-form-item :label="isSpecialAssignee ? '办理人' : '办理用户'">
              <el-select
                v-model="selectedNode.config.assignee"
                clearable
                filterable
                :loading="roleUsersLoading"
                :disabled="isSpecialAssignee"
                :placeholder="assigneeUserPlaceholder"
                @change="dirty = true"
              >
                <el-option
                  v-for="u in assigneeUserOptions"
                  :key="u.id"
                  :label="u.nickname"
                  :value="`user:${u.id}`"
                />
              </el-select>
              <div v-if="roleFilterValue && !isSpecialAssignee" class="field-hint">
                已按所选角色过滤，只能单选其中一个用户；不选用户则默认由该角色下全部启用用户办理。
              </div>
            </el-form-item>
            <el-form-item v-if="selectedNode.type === 'countersign'" label="会签通过比例（%）">
              <el-input-number v-model="selectedNode.config.approveRatio" :min="1" :max="100" @change="dirty = true" />
            </el-form-item>
          </template>

          <el-form-item v-if="selectedNode.type === 'condition'" label="判断说明">
            <el-input v-model="selectedNode.config.note" type="textarea" :rows="2" @input="dirty = true" />
          </el-form-item>
        </el-form>

        <div class="props-section">
          <div class="props-section-label">事件监听</div>
          <FlowListenerEditor
            v-model="selectedNode.listeners"
            :events="nodeEvents"
            :options="listenerOptions"
            @change="dirty = true"
          />
        </div>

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
            <el-switch v-model="selectedEdge.defaultBranch" active-text="是" inactive-text="否" inline-prompt
              @change="dirty = true" />
          </el-form-item>
        </el-form>

        <div class="props-section">
          <div class="props-section-label">条件命中监听</div>
          <FlowListenerEditor
            v-model="selectedEdge.listeners"
            :events="edgeEvents"
            :options="listenerOptions"
            @change="dirty = true"
          />
        </div>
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
import { computed, onMounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowLeft, ArrowRight, Refresh, Search } from '@element-plus/icons-vue'
import {
  getProcessesApi,
  getDesignerDslApi,
  saveDesignerDslApi,
  publishProcessApi,
  exportProcessDefApi,
  getListenerOptionsApi,
  getRoleUserOptionsApi
} from '@/api/process'
import { getRoleSelectApi } from '@/api/role'
import { getUserOptionsApi } from '@/api/user'
import FlowListenerEditor from './components/FlowListenerEditor.vue'
import NodeGlyph from './components/NodeGlyph.vue'
import type { FlowListenerDef, WfListenerOptionVO, WfProcessVO } from '@/types/process'
import type { WfUserOptionVO } from '@/types/workflow'

interface FlowNode {
  id: string
  type: string
  name: string
  pos: { x: number; y: number }
  config: Record<string, any>
  /** 引擎扩展点：到节点 / 办理完成时执行的 Bean 方法 */
  listeners?: FlowListenerDef[]
}
interface FlowEdge {
  id: string
  from: string
  to: string
  condition?: string
  defaultBranch?: boolean
  /** 引擎扩展点：该边被选中时执行的 Bean 方法 */
  listeners?: FlowListenerDef[]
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

const NODE_W = 176
const NODE_H = 60
const NODE_RADIUS = 10
const EVENT_SIZE = 48
const GATEWAY_SIZE = 58
const PROCESS_PAGE_SIZE = 200

/** BPMN 用户任务左上角的小人图标（24×24 坐标系） */
const USER_TASK_ICON = 'M12 11.5a3.75 3.75 0 1 0 0-7.5 3.75 3.75 0 0 0 0 7.5zM5 20.5c0-3.6 3.1-6.2 7-6.2s7 2.6 7 6.2'

/** 节点类型元信息：BPMN 图形语言（形状由类型决定，颜色只做语义区分） */
interface NodeMeta {
  label: string
  color: string
}
const NODE_META: Record<string, NodeMeta> = {
  start: {
    label: '开始',
    color: 'var(--radish-success)',
  },
  approval: {
    label: '审批',
    color: 'var(--radish-primary)',
  },
  condition: {
    label: '条件',
    color: 'var(--radish-warning)',
  },
  countersign: {
    label: '会签',
    color: 'var(--radish-purple)',
  },
  parallel: {
    label: '并行/汇聚',
    color: 'var(--radish-info)',
  },
  end: {
    label: '结束',
    color: 'var(--radish-danger)',
  }
}
const FALLBACK_META: NodeMeta = {
  label: '节点',
  color: 'var(--radish-info)',
}

function nodeMeta(type: string): NodeMeta {
  return NODE_META[type] ?? FALLBACK_META
}

const palette = Object.keys(NODE_META).map((type) => ({ type, label: NODE_META[type].label }))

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
/** 右侧属性面板收起态：只留一条窄栏，画布可变宽 */
const propsCollapsed = ref(false)
/** 左侧流程目录收起态：与右侧同一套窄栏交互 */
const sideCollapsed = ref(false)

const roleOptions = ref<{ id: string; code: string; name: string }[]>([])
const userOptions = ref<{ id: string; nickname: string }[]>([])

const selectedNode = computed(() =>
  selectedType.value === 'node' ? nodes.value.find((n) => n.id === selectedId.value) ?? null : null
)
const selectedEdge = computed(() =>
  selectedType.value === 'edge' ? edges.value.find((e) => e.id === selectedId.value) ?? null : null
)

/* ---------- 办理人：角色筛选 + 用户单选 ---------- */
const SPECIAL_ASSIGNEES = ['initiator', 'deptLeader']
/** 旧设计器曾把 code 缺失的角色写成 role:undefined，回显时按未选择处理 */
function normalizeRoleCode(value: string) {
  return !value || value === 'undefined' || value === 'null' ? '' : value
}
const roleUsers = ref<WfUserOptionVO[]>([])
const roleUsersLoading = ref(false)
let roleUsersSeq = 0

/** 从 DSL 还原"办理角色"：优先 special / role:{code}，其次设计器记下的 assigneeRole */
const roleFilterValue = computed(() => {
  const node = selectedNode.value
  if (!node) return ''
  const assignee = String(node.config?.assignee ?? '')
  if (SPECIAL_ASSIGNEES.includes(assignee)) return assignee
  if (assignee.startsWith('role:')) return normalizeRoleCode(assignee.slice('role:'.length))
  return normalizeRoleCode(String(node.config?.assigneeRole ?? ''))
})

const isSpecialAssignee = computed(() => SPECIAL_ASSIGNEES.includes(roleFilterValue.value))

/** 角色未选时给全部用户；选了角色只给该角色用户；特殊规则不给用户下拉 */
const assigneeUserOptions = computed(() => {
  if (isSpecialAssignee.value) return []
  return roleFilterValue.value ? roleUsers.value : userOptions.value
})

const assigneeUserPlaceholder = computed(() => {
  if (isSpecialAssignee.value) return '已由上方规则指定办理人'
  return roleFilterValue.value ? '该角色下用户（单选，留空则角色全员办理）' : '全部启用用户（单选）'
})

/** 选角色即写回 DSL：特殊值直接作 assignee；真实角色写 role:{code} + assigneeRole 供回显 */
function onAssigneeRoleChange(value: string) {
  const node = selectedNode.value
  if (!node) return
  const code = value || ''
  if (SPECIAL_ASSIGNEES.includes(code)) {
    node.config.assignee = code
    node.config.assigneeRole = ''
  } else if (code) {
    node.config.assignee = `role:${code}`
    node.config.assigneeRole = code
  } else {
    node.config.assignee = ''
    node.config.assigneeRole = ''
  }
  dirty.value = true
}

/** 角色变化后重拉候选用户；序号防止快速切换时旧响应覆盖新角色 */
watch(roleFilterValue, async (code) => {
  const seq = ++roleUsersSeq
  if (!code || SPECIAL_ASSIGNEES.includes(code)) {
    roleUsers.value = []
    roleUsersLoading.value = false
    return
  }
  roleUsersLoading.value = true
  try {
    const users = await getRoleUserOptionsApi(code)
    if (seq === roleUsersSeq) roleUsers.value = users || []
  } catch {
    if (seq === roleUsersSeq) roleUsers.value = []
  } finally {
    if (seq === roleUsersSeq) roleUsersLoading.value = false
  }
}, { immediate: true })

/** 监听器 Bean 下拉选项（实现 FlowListener 的后端 Bean） */
const listenerOptions = ref<WfListenerOptionVO[]>([])

/** 只有审批/会签节点存在"办理完成"这个时刻，其它节点只能监听到达 */
const nodeEvents = computed(() => {
  const type = selectedNode.value?.type
  if (type === 'approval' || type === 'countersign') {
    return [
      { label: '到达节点', value: 'node_enter' },
      { label: '办理完成', value: 'node_leave' }
    ]
  }
  return [{ label: '到达节点', value: 'node_enter' }]
})

const edgeEvents = [{ label: '连线被选中', value: 'edge_taken' }]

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
    config: { ...(n.config || {}) },
    listeners: (n.listeners || []).map((l) => ({ ...l }))
  }))
  edges.value = (dsl.edges || []).map((e) => ({
    id: e.id,
    from: e.from,
    to: e.to,
    condition: e.condition || '',
    defaultBranch: e.defaultBranch || false,
    listeners: (e.listeners || []).map((l) => ({ ...l }))
  }))
  recalcCanvas()
}

function recalcCanvas() {
  let maxX = 1200
  let maxY = 700
  nodes.value.forEach((n) => {
    const { w, h } = nodeSize(n)
    maxX = Math.max(maxX, n.pos.x + w + 160)
    maxY = Math.max(maxY, n.pos.y + h + 80)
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
  const p = canvasPoint(e)
  const { w, h } = sizeOfType(type)
  nodes.value.push({
    id: genId('n'),
    type,
    name: defaultNodeName(type),
    // 以鼠标位置为图形中心落点，避免小尺寸的事件/网关偏到右下
    pos: { x: Math.max(0, p.x - w / 2), y: Math.max(0, p.y - h / 2) },
    config: {},
    listeners: []
  })
  dirty.value = true
  recalcCanvas()
}

function defaultNodeName(type: string) {
  return type === 'parallel' ? '并行' : nodeMeta(type).label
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
  edges.value.push({ id: genId('e'), from, to, condition: '', defaultBranch: false, listeners: [] })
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

/* ---------- BPMN 图形辅助 ---------- */
function isEvent(type: string) {
  return type === 'start' || type === 'end'
}
function isGateway(type: string) {
  return type === 'condition' || type === 'parallel'
}
function isTaskNode(type: string) {
  return !isEvent(type) && !isGateway(type)
}

/** 三种图形共用 60 高：图形垂直居中，锚点同高，连线保持水平 */
function sizeOfType(type: string) {
  const w = isEvent(type) ? EVENT_SIZE : isGateway(type) ? GATEWAY_SIZE : NODE_W
  return { w, h: NODE_H }
}
function nodeSize(node: FlowNode) {
  return sizeOfType(node.type)
}
function nodeCenter(node: FlowNode) {
  const { w, h } = nodeSize(node)
  return { x: node.pos.x + w / 2, y: node.pos.y + h / 2 }
}
/** 出边从图形右边界中点出发 */
function outAnchor(node: FlowNode) {
  const { w, h } = nodeSize(node)
  return { x: node.pos.x + w, y: node.pos.y + h / 2 }
}
/** 入边落在图形左边界中点 */
function inAnchor(node: FlowNode) {
  const { h } = nodeSize(node)
  return { x: node.pos.x, y: node.pos.y + h / 2 }
}
/** 事件/网关的名称写在图形实际底边下方（图形比逻辑框矮，不能用框高算） */
function captionY(node: FlowNode) {
  const halfShape = isEvent(node.type) ? EVENT_SIZE / 2 : GATEWAY_SIZE / 2
  return node.pos.y + NODE_H / 2 + halfShape + 16
}

/** 网关菱形：左右顶点正好落在锚点上 */
function gatewayPoints(node: FlowNode) {
  const { w, h } = nodeSize(node)
  const cx = node.pos.x + w / 2
  const cy = node.pos.y + h / 2
  return `${cx},${node.pos.y} ${node.pos.x + w},${cy} ${cx},${node.pos.y + h} ${node.pos.x},${cy}`
}
/** 排他网关画 X，并行网关画 +（BPMN 标准标记） */
function gatewaySymbol(type: string) {
  return type === 'condition' ? 'M-5.5 -5.5L5.5 5.5M5.5 -5.5L-5.5 5.5' : 'M0 -7V7M-7 0H7'
}
function gatewaySymbolTransform(node: FlowNode) {
  const c = nodeCenter(node)
  return `translate(${c.x}, ${c.y})`
}
/** 会签 = 多实例任务，底部三条竖线（BPMN 多实例标记） */
function multiInstanceMarker(node: FlowNode) {
  const cx = nodeCenter(node).x
  const y = node.pos.y + NODE_H - 10
  return `M${cx - 5} ${y - 4}V${y + 4}M${cx} ${y - 4}V${y + 4}M${cx + 5} ${y - 4}V${y + 4}`
}
/** 用户任务图标固定在左上角 */
function taskIconTransform(node: FlowNode) {
  return `translate(${node.pos.x + 12}, ${node.pos.y + 10}) scale(${16 / 24})`
}
function edgePath(edge: FlowEdge) {
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return ''
  const a = outAnchor(from)
  const b = inAnchor(to)
  const mx = (a.x + b.x) / 2
  return `M ${a.x} ${a.y} C ${mx} ${a.y}, ${mx} ${b.y}, ${b.x} ${b.y}`
}
function edgeLabel(edge: FlowEdge) {
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return { x: 0, y: 0 }
  const a = outAnchor(from)
  const b = inAnchor(to)
  return { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 - 12 }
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
  if (saving.value || !currentKey.value) return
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
  if (publishing.value || !currentKey.value) return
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
/** 卡片文字宽度有限：按视觉宽度估算（汉字 1、半角 0.55），完整名称由 SVG title 提供悬停提示 */
function elide(text: string, maxUnits = 8) {
  if (!text) return ''
  let used = 0
  let out = ''
  for (const ch of text) {
    used += /[\u4e00-\u9fa5]/.test(ch) ? 1 : 0.55
    if (used > maxUnits) return `${out}…`
    out += ch
  }
  return out
}

let seq = 0
function genId(prefix: string) {
  seq += 1
  return `${prefix}_${Date.now().toString(36)}_${seq}`
}

function typeLabel(type: string) {
  return nodeMeta(type).label
}

async function loadOptions() {
  try {
    const roles = await getRoleSelectApi()
    roleOptions.value = (roles || []).map((r) => ({ id: String(r.id), code: r.code, name: r.name }))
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
  try {
    listenerOptions.value = await getListenerOptionsApi()
  } catch {
    listenerOptions.value = []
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
  flex: 0 0 230px;
  flex-direction: column;
  min-height: 0;
  padding: var(--radish-space-3);
  gap: var(--radish-space-2);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
  transition: flex-basis var(--radish-transition), padding var(--radish-transition);
}

/* 收起态只留一条窄栏，画布宽度自动补上 */
.designer-side.is-collapsed {
  flex-basis: 40px;
  align-items: center;
  padding: var(--radish-space-2) 0;
}

.designer-side.is-collapsed .side-title,
.designer-side.is-collapsed .side-refresh,
.designer-side.is-collapsed .side-search,
.designer-side.is-collapsed .process-list,
.designer-side.is-collapsed .palette {
  display: none;
}

.side-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--radish-space-1);
  min-height: 24px;
}

.designer-side.is-collapsed .side-head {
  justify-content: center;
}

.side-actions {
  display: flex;
  align-items: center;
  gap: var(--radish-space-1);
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
  overscroll-behavior: contain;
  padding-right: var(--radish-space-1);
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

@media (hover: hover) {
  .process-item:hover {
    background: var(--radish-fill);
  }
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
  transition: background-color var(--radish-transition), border-color var(--radish-transition);
}

@media (hover: hover) {
  .palette-item:hover {
    background: var(--radish-bg-card);
    border-color: var(--radish-border);
  }
}

.palette-item:active {
  cursor: grabbing;
}

.palette-icon {
  display: inline-flex;
  flex: 0 0 24px;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  color: var(--node-color);
}

.palette-icon svg {
  width: 20px;
  height: 20px;
}

/* BPMN 缩略图形状统一由 NodeGlyph 组件维护，palette 与收起窄条共用 */
.palette-label {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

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
  overscroll-behavior: contain;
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

.node-group:active {
  cursor: grabbing;
}

/* ---------- BPMN 图形 ---------- */
/* 开始/结束事件：细圈 / 粗圈 */
.node-event {
  fill: var(--radish-bg-card);
  stroke: var(--node-color);
  stroke-width: 2;
  filter: drop-shadow(var(--radish-shadow-soft));
  transition: stroke-width var(--radish-transition), filter var(--radish-transition);
}

.node-event.event-end {
  stroke-width: 4;
}

/* 网关：菱形 + 内部标记 */
.node-gateway {
  fill: var(--radish-bg-card);
  stroke: var(--node-color);
  stroke-width: 2;
  stroke-linejoin: round;
  filter: drop-shadow(var(--radish-shadow-soft));
  transition: stroke-width var(--radish-transition), filter var(--radish-transition);
}

.gateway-symbol {
  fill: none;
  stroke: var(--node-color);
  stroke-width: 2;
  stroke-linecap: round;
  pointer-events: none;
}

/* 用户任务：圆角矩形 + 左上角图标 */
.node-task {
  fill: var(--radish-bg-card);
  stroke: var(--node-color);
  stroke-width: 1.5;
  filter: drop-shadow(var(--radish-shadow-soft));
  transition: stroke-width var(--radish-transition), filter var(--radish-transition);
}

.node-task-icon {
  fill: none;
  stroke: var(--node-color);
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0.85;
  pointer-events: none;
}

.node-mi {
  fill: none;
  stroke: var(--node-color);
  stroke-width: 1.5;
  stroke-linecap: round;
  pointer-events: none;
}

/* ---------- 名称 ---------- */
.node-task-title {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
  fill: var(--radish-text-primary);
  text-anchor: middle;
  pointer-events: none;
  user-select: none;
}

/* 事件/网关名称在图下方，加页面底色描边避免与连线粘连 */
.node-caption {
  font-size: var(--radish-font-xs);
  fill: var(--radish-text-regular);
  text-anchor: middle;
  paint-order: stroke;
  stroke: var(--radish-bg-page);
  stroke-width: 3px;
  stroke-linejoin: round;
  pointer-events: none;
  user-select: none;
}

/* ---------- 状态 ---------- */
@media (hover: hover) {
  .node-group:hover .node-gateway,
  .node-group:hover .node-task {
    filter: drop-shadow(var(--radish-shadow-hover));
  }
}

.node-group.is-active .node-event,
.node-group.is-active .node-gateway,
.node-group.is-active .node-task {
  filter: drop-shadow(0 0 4px var(--node-color));
}

.node-group.is-active .node-event {
  stroke-width: 3;
}

.node-group.is-active .node-event.event-end {
  stroke-width: 5;
}

.node-group.is-active .node-gateway {
  stroke-width: 3;
}

.node-group.is-active .node-task {
  stroke-width: 2.5;
}

.node-group.is-link-source .node-event,
.node-group.is-link-source .node-gateway,
.node-group.is-link-source .node-task {
  stroke-dasharray: 6 3;
}

/* 锚点：BPMN 图形默认不显示端口，hover/选中才显形 */
.node-port {
  fill: var(--radish-bg-card);
  stroke: var(--node-color);
  stroke-width: 1.5;
  opacity: 0;
  pointer-events: none;
  transition: opacity var(--radish-transition), fill var(--radish-transition);
}

.node-group.is-active .node-port {
  opacity: 1;
}

@media (hover: hover) {
  .node-group:hover .node-port {
    opacity: 1;
    fill: var(--node-color);
  }
}

.edge-path {
  fill: none;
  stroke: var(--radish-text-secondary);
  stroke-width: 1.5;
  cursor: pointer;
}

.edge-arrow {
  fill: var(--radish-text-secondary);
}

.edge-path.is-active {
  stroke: var(--radish-primary);
  stroke-width: 2;
}

@media (hover: hover) {
  .edge-path:hover {
    stroke: var(--radish-primary);
    stroke-width: 2;
  }
}

.edge-label {
  font-size: var(--radish-font-xs);
  fill: var(--radish-text-secondary);
  text-anchor: middle;
  paint-order: stroke;
  stroke: var(--radish-bg-page);
  stroke-width: 3px;
  stroke-linejoin: round;
}

/* ---------- 右侧 ---------- */
.designer-props {
  display: flex;
  flex: 0 0 260px;
  flex-direction: column;
  min-height: 0;
  padding: var(--radish-space-3);
  gap: var(--radish-space-2);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
  transition: flex-basis var(--radish-transition), padding var(--radish-transition);
}

/* 收起态只留一条窄栏，画布宽度自动补上 */
.designer-props.is-collapsed {
  flex-basis: 40px;
  align-items: center;
  padding: var(--radish-space-2) 0;
}

.designer-props.is-collapsed .props-body,
.designer-props.is-collapsed .props-empty {
  display: none;
}

.props-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: var(--radish-space-1);
  min-height: 24px;
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-text-primary);
}

.designer-props.is-collapsed .props-head {
  justify-content: center;
}

.designer-props.is-collapsed .props-title {
  display: none;
}

/* ---------- 两侧共用：折叠开关与竖排栏 ---------- */
.panel-toggle {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  padding: 0;
  color: var(--radish-text-secondary);
  cursor: pointer;
  background: transparent;
  border: none;
  border-radius: var(--radish-radius-sm);
  transition: color var(--radish-transition), background-color var(--radish-transition);
}

@media (hover: hover) {
  .panel-toggle:hover {
    color: var(--radish-primary);
    background: var(--radish-fill);
  }
}

.panel-toggle:focus-visible {
  outline: 2px solid var(--radish-primary);
  outline-offset: 1px;
}

/* 竖排栏容器：右侧是整条可点按钮，左侧由「标题 + 快捷节点」两段组成 */
.panel-rail {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  gap: var(--radish-space-2);
  width: 100%;
  min-height: 0;
  padding: var(--radish-space-2) 0 0;
  overflow-y: auto;
  overscroll-behavior: contain;
  color: var(--radish-text-secondary);
  scrollbar-width: none;
}

.panel-rail::-webkit-scrollbar {
  display: none;
}

/* 整条竖栏即展开入口（右侧属性面板） */
.panel-rail--action {
  cursor: pointer;
  background: transparent;
  border: none;
  transition: background-color var(--radish-transition);
}

@media (hover: hover) {
  .panel-rail--action:hover {
    background: var(--radish-fill);
  }
}

.panel-rail--action:focus-visible {
  outline: 2px solid var(--radish-primary);
  outline-offset: -2px;
}

/* 左侧竖排标题：只有标题这截负责展开，下方图标要留给拖拽 */
.panel-rail-head {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 100%;
  padding: var(--radish-space-1) 0;
  color: inherit;
  cursor: pointer;
  background: transparent;
  border: none;
  border-radius: var(--radish-radius-sm);
  transition: color var(--radish-transition), background-color var(--radish-transition);
}

@media (hover: hover) {
  .panel-rail-head:hover {
    color: var(--radish-primary);
    background: var(--radish-fill);
  }
}

.panel-rail-head:focus-visible {
  outline: 2px solid var(--radish-primary);
  outline-offset: -2px;
}

/* 收起态也保留节点图标：拖到画布即新建节点，不必先展开 */
.rail-palette {
  display: flex;
  flex: 0 0 auto;
  flex-direction: column;
  align-items: center;
  gap: var(--radish-space-1);
  width: 100%;
  padding-top: var(--radish-space-2);
  margin-top: var(--radish-space-1);
  border-top: 1px solid var(--radish-border-light);
}

.rail-palette-item {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 26px;
  height: 26px;
  color: var(--node-color);
  cursor: grab;
  border: 1px solid transparent;
  border-radius: var(--radish-radius-sm);
  transition: background-color var(--radish-transition), border-color var(--radish-transition);
}

@media (hover: hover) {
  .rail-palette-item:hover {
    background: var(--radish-fill);
    border-color: var(--radish-border-light);
  }
}

.rail-palette-item:active {
  cursor: grabbing;
}

.rail-palette-item svg {
  width: 18px;
  height: 18px;
}

.panel-rail-text {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  letter-spacing: 2px;
  writing-mode: vertical-rl;
}

/* 收起时仍有选中对象，用一个小圆点提示面板里有内容 */
.panel-rail-dot {
  width: 5px;
  height: 5px;
  background: var(--radish-primary);
  border-radius: 50%;
}

.props-body {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  overscroll-behavior: contain;
}

.props-section {
  margin-top: var(--radish-space-3);
  padding-top: var(--radish-space-2);
  border-top: 1px dashed var(--radish-border-light);
}

.props-section-label {
  margin-bottom: var(--radish-space-2);
  font-size: var(--radish-font-xs);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-text-secondary);
}

.field-hint {
  margin-top: var(--radish-space-1);
  font-size: var(--radish-font-xs);
  line-height: 1.5;
  color: var(--radish-text-secondary);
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
