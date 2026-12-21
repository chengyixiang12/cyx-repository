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
          <el-tooltip :content="edgeStyle === 'curve' ? '将所有连线拉直' : '将所有连线恢复为曲线'" placement="bottom">
            <el-button size="small" :disabled="!currentKey" @click="toggleEdgeStyle">
              {{ edgeStyle === 'curve' ? '拉直连线' : '恢复曲线' }}
            </el-button>
          </el-tooltip>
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
              markerWidth="10"
              markerHeight="10"
              orient="auto-start-reverse"
            >
              <path d="M0 1L10 5L0 9z" class="edge-arrow" />
            </marker>
          </defs>

          <!-- 连线 -->
          <g v-for="edge in edges" :key="edge.id" class="edge-group">
            <path
              :d="edgePath(edge)"
              class="edge-path"
              :class="{ 'is-active': selectedType === 'edge' && selectedId === edge.id }"
              marker-end="url(#edge-arrow)"
            />
            <!-- 透明粗热区：细线难以点中，用它承载点击与右键 -->
            <path
              :d="edgePath(edge)"
              class="edge-hit"
              @click.stop="selectEdge(edge)"
              @contextmenu.prevent="openEdgeContextMenu(edge, $event)"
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
            @contextmenu.prevent="openNodeContextMenu(node, $event)"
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
              <path v-if="node.type === 'countersign' || node.type === 'orSign'" class="node-mi" :d="multiInstanceMarker(node)" />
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
            <el-input ref="nodeNameInputRef" v-model="selectedNode.name" @input="dirty = true" />
          </el-form-item>
          <el-form-item label="节点类型">
            <el-input :model-value="typeLabel(selectedNode.type)" disabled />
          </el-form-item>

          <template v-if="selectedNode.type === 'approval' || selectedNode.type === 'countersign' || selectedNode.type === 'orSign'">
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
            <el-form-item :label="isMultiUserNode ? (isCountersignNode ? '会签用户' : '或签用户') : (isSpecialAssignee ? '办理人' : '办理用户')">
              <el-select
                v-model="assigneeModel"
                :multiple="isMultiUserNode"
                collapse-tags
                collapse-tags-tooltip
                clearable
                filterable
                :loading="roleUsersLoading"
                :disabled="userSelectDisabled"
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
              <div v-if="isCountersignNode && roleFilterValue && !isSpecialAssignee" class="field-hint">
                已选角色，将由该角色下全部启用用户共同会签，无需再选用户。
              </div>
              <div v-else-if="isCountersignNode" class="field-hint">
                可多选用户共同会签，达到下方通过比例后流程继续。
              </div>
              <div v-else-if="isOrSignNode && roleFilterValue && !isSpecialAssignee" class="field-hint">
                已选角色，将由该角色下全部启用用户共同或签，任一人通过即可。
              </div>
              <div v-else-if="isOrSignNode" class="field-hint">
                可多选用户共同或签，任一人通过流程即继续，其余待办自动关闭；驳回仍是一人驳回即退回。
              </div>
              <div v-else-if="roleFilterValue && !isSpecialAssignee" class="field-hint">
                已按所选角色过滤，请单选一个用户作为唯一办理人；审批节点仅支持单人，多人请改用会签或或签节点。
              </div>
            </el-form-item>
            <el-form-item v-if="selectedNode.type === 'countersign'" label="会签通过比例（%）">
              <el-input-number v-model="selectedNode.config.approveRatio" :min="1" :max="100" @change="dirty = true" />
              <div class="field-hint">达到该比例的会签人通过后流程继续；选 100 表示需全部同意。驳回仍是一人驳回即退回。</div>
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

        <el-button type="danger" plain size="small" class="props-del" :disabled="!canDeleteNode(selectedNode)" @click="removeSelectedNode">
          删除该节点
        </el-button>
      </div>

      <div v-else-if="selectedType === 'edge' && selectedEdge" class="props-body">
        <el-form label-position="top" size="small">
          <el-form-item label="流转条件">
            <el-input ref="edgeConditionInputRef" v-model="selectedEdge.condition" placeholder="如 amount > 5000" @input="dirty = true" />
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

    <!-- 右键菜单：节点 / 连线共用，跟随鼠标定位，点击画布或按 Esc 关闭 -->
    <div
      v-if="contextMenu.visible"
      class="ctx-menu"
      :style="{ left: contextMenu.x + 'px', top: contextMenu.y + 'px' }"
      @click.stop
      @contextmenu.prevent.stop
    >
      <!-- 连线菜单 -->
      <template v-if="contextMenu.edge">
        <div class="ctx-menu__head">{{ ctxEdgeLabel }}</div>
        <button type="button" class="ctx-menu__item" @click="ctxEditEdge">
          <el-icon><EditPen /></el-icon><span>编辑流转条件</span>
        </button>
        <button type="button" class="ctx-menu__item" @click="ctxInsertNode">
          <el-icon><Plus /></el-icon><span>在此处插入节点</span>
        </button>
        <button type="button" class="ctx-menu__item" @click="ctxReverseEdge">
          <el-icon><Switch /></el-icon><span>反转连线方向</span>
        </button>
        <div class="ctx-menu__divider" />
        <button type="button" class="ctx-menu__item is-danger" @click="ctxDeleteEdge">
          <el-icon><Delete /></el-icon><span>删除连线</span>
        </button>
      </template>
      <!-- 节点菜单 -->
      <template v-else-if="contextMenu.node">
        <div class="ctx-menu__head">{{ ctxNodeMeta.label }} · {{ elide(contextMenu.node.name, 10) }}</div>
        <button type="button" class="ctx-menu__item" @click="ctxEdit">
          <el-icon><EditPen /></el-icon><span>编辑属性</span>
        </button>
        <button type="button" class="ctx-menu__item" @click="ctxRename">
          <el-icon><Edit /></el-icon><span>重命名</span>
        </button>
        <button type="button" class="ctx-menu__item" @click="ctxDuplicate">
          <el-icon><CopyDocument /></el-icon><span>复制节点</span>
        </button>
        <button type="button" class="ctx-menu__item" @click="ctxStartLink">
          <el-icon><Link /></el-icon><span>从这里连线</span>
        </button>
        <div class="ctx-menu__divider" />
        <button type="button" class="ctx-menu__item" @click="ctxCopyId">
          <el-icon><Document /></el-icon><span>复制节点 ID</span>
        </button>
        <button
          type="button"
          class="ctx-menu__item is-danger"
          :disabled="ctxNodeCannotDelete"
          @click="ctxDelete"
        >
          <el-icon><Delete /></el-icon><span>删除节点</span>
        </button>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowLeft,
  ArrowRight,
  CopyDocument,
  Delete,
  Document,
  Edit,
  EditPen,
  Link,
  Plus,
  Refresh,
  Search,
  Switch
} from '@element-plus/icons-vue'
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
  orSign: {
    label: '或签',
    color: 'var(--radish-cyan)',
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
/** 连线样式：curve=贝塞尔曲线，straight=直线（一键拉直） */
const edgeStyle = ref<'curve' | 'straight'>('curve')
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
/** 属性面板内可聚焦的输入框：右键菜单「编辑属性 / 编辑流转条件」点击后自动聚焦，给出明确反馈 */
type FocusableInput = { focus: () => void }
const nodeNameInputRef = ref<FocusableInput | null>(null)
const edgeConditionInputRef = ref<FocusableInput | null>(null)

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

/** 会签节点：不选角色时办理用户可多选，选角色时由角色全员会签 */
const isCountersignNode = computed(() => selectedNode.value?.type === 'countersign')
/** 或签节点：多人中任一人通过即推进 */
const isOrSignNode = computed(() => selectedNode.value?.type === 'orSign')
/** 多人办理节点（会签/或签）：办理用户可多选，选角色时由角色全员办理 */
const isMultiUserNode = computed(() => isCountersignNode.value || isOrSignNode.value)

/**
 * 办理用户双向绑定：
 * - 普通审批/选中角色：单值字符串（user:id 或 role:code）
 * - 会签且未选角色：多选字符串数组，DSL 里以逗号拼接存到 config.assignee（user:1,user:2）
 */
const assigneeModel = computed({
  get(): string | string[] {
    const node = selectedNode.value
    const raw = String(node?.config?.assignee ?? '')
    if (isMultiUserNode.value) {
      // 选角色时由角色全员办理，assignee 为 role:code，这里给空数组（下拉已禁用）
      if (roleFilterValue.value || raw.startsWith('role:')) return []
      return raw ? raw.split(',').map((v) => v.trim()).filter(Boolean) : []
    }
    // 审批节点仅支持单人：历史脏数据（role:code 或逗号多用户）回显为空，强制重新单选
    if (raw.startsWith('role:') || raw.includes(',')) return ''
    return raw
  },
  set(value: string | string[]) {
    const node = selectedNode.value
    if (!node) return
    node.config.assignee = Array.isArray(value) ? value.join(',') : value
    dirty.value = true
  }
})

/** 特殊规则禁用；会签/或签节点选角色后由角色全员办理，用户下拉禁用；普通审批选角色仍可单选收窄 */
const userSelectDisabled = computed(() => isSpecialAssignee.value || (isMultiUserNode.value && !!roleFilterValue.value))

/** 角色未选时给全部用户；选了角色只给该角色用户；特殊规则不给用户下拉 */
const assigneeUserOptions = computed(() => {
  if (isSpecialAssignee.value) return []
  return roleFilterValue.value ? roleUsers.value : userOptions.value
})

const assigneeUserPlaceholder = computed(() => {
  if (isSpecialAssignee.value) return '已由上方规则指定办理人'
  if (isCountersignNode.value && !roleFilterValue.value) return '可多选用户共同会签'
  if (isCountersignNode.value) return '该角色下用户（由角色全员会签）'
  if (isOrSignNode.value && !roleFilterValue.value) return '可多选用户共同或签'
  if (isOrSignNode.value) return '该角色下用户（由角色全员或签）'
  return roleFilterValue.value ? '从该角色下单选一个用户（审批仅支持单人）' : '全部启用用户（单选）'
})

/**
 * 选角色写回 DSL。
 * - 特殊规则（发起人本人/部门负责人）：直接作 assignee，单人。
 * - 真实角色：记入 assigneeRole 仅用于筛选候选用户。
 *   · 会签/或签节点：assignee 写 role:{code}，由角色下全部启用用户共同办理（多人）。
 *   · 审批节点：清空 assignee，强制用户从角色下单选一个（user:{id}），因为审批仅支持单人。
 */
function onAssigneeRoleChange(value: string) {
  const node = selectedNode.value
  if (!node) return
  const code = value || ''
  if (SPECIAL_ASSIGNEES.includes(code)) {
    node.config.assignee = code
    node.config.assigneeRole = ''
  } else if (code) {
    node.config.assigneeRole = code
    if (isMultiUserNode.value) {
      node.config.assignee = `role:${code}`
    } else {
      node.config.assignee = ''
    }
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

/** 只有审批/会签/或签节点存在"办理完成"这个时刻，其它节点只能监听到达 */
const nodeEvents = computed(() => {
  const type = selectedNode.value?.type
  if (type === 'approval' || type === 'countersign' || type === 'orSign') {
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

/** 开始节点全局唯一（引擎只认第一个），画布上已存在即不允许再放/复制 */
function hasStartNode() {
  return nodes.value.some((n) => n.type === 'start')
}

function onDrop(e: DragEvent) {
  const type = e.dataTransfer?.getData('node-type')
  if (!type || !currentKey.value) return
  if (type === 'start' && hasStartNode()) {
    ElMessage.warning('一个流程只能有一个开始节点')
    return
  }
  const p = canvasPoint(e)
  const { w, h } = sizeOfType(type)
  nodes.value.push({
    id: genId('n'),
    type,
    name: defaultNodeName(type),
    // 以鼠标位置为图形中心落点，避免小尺寸的事件/网关偏到右下
    pos: { x: Math.max(0, p.x - w / 2), y: Math.max(0, p.y - h / 2) },
    config: type === 'countersign' ? { approveRatio: 100 } : {},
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
  // 只响应左键拖拽，右键交给上下文菜单
  if (e.button !== 0 || mode.value === 'link') return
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

/* ---------- 节点 / 连线右键菜单 ---------- */
interface ContextMenuState {
  visible: boolean
  x: number
  y: number
  node: FlowNode | null
  edge: FlowEdge | null
}
const contextMenu = ref<ContextMenuState>({ visible: false, x: 0, y: 0, node: null, edge: null })
const ctxNodeMeta = computed(() => nodeMeta(contextMenu.value.node?.type ?? ''))
const ctxNodeCannotDelete = computed(() => {
  const node = contextMenu.value.node
  return !node || !canDeleteNode(node)
})
/** 连线菜单标题：源节点名 → 目标节点名 */
const ctxEdgeLabel = computed(() => {
  const edge = contextMenu.value.edge
  if (!edge) return '连线'
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  return `${from ? elide(from.name, 8) : '?'} → ${to ? elide(to.name, 8) : '?'}`
})

/** 菜单定位：用 clientX/clientY 相对视口，并做边界收敛避免溢出屏幕右/下边缘 */
function placeContextMenu(e: MouseEvent, menuW: number, menuH: number) {
  return {
    x: Math.min(e.clientX, window.innerWidth - menuW - 8),
    y: Math.min(e.clientY, window.innerHeight - menuH - 8)
  }
}

function openNodeContextMenu(node: FlowNode, e: MouseEvent) {
  e.stopPropagation()
  selectNode(node)
  const pos = placeContextMenu(e, 168, 320)
  contextMenu.value = { visible: true, ...pos, node, edge: null }
}

function openEdgeContextMenu(edge: FlowEdge, e: MouseEvent) {
  e.stopPropagation()
  selectEdge(edge)
  const pos = placeContextMenu(e, 168, 220)
  contextMenu.value = { visible: true, ...pos, node: null, edge }
}

function closeContextMenu() {
  contextMenu.value.visible = false
}

function onDocClick() {
  if (contextMenu.value.visible) closeContextMenu()
}

function onDocKeydown(e: KeyboardEvent) {
  if (e.key === 'Escape' && contextMenu.value.visible) closeContextMenu()
}

function ctxEdit() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (!node) return
  propsCollapsed.value = false
  selectNode(node)
  nextTick(() => nodeNameInputRef.value?.focus())
}

async function ctxRename() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (!node) return
  try {
    const { value } = await ElMessageBox.prompt('请输入新的节点名称', '重命名节点', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputValue: node.name,
      inputPattern: /\S+/,
      inputErrorMessage: '名称不能为空'
    })
    const name = String(value || '').trim()
    if (name && name !== node.name) {
      node.name = name
      dirty.value = true
    }
  } catch {
    // 用户取消
  }
}

function ctxDuplicate() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (!node) return
  if (node.type === 'start' && hasStartNode()) {
    ElMessage.warning('一个流程只能有一个开始节点，不能复制')
    return
  }
  const copy: FlowNode = {
    id: genId('n'),
    type: node.type,
    name: `${node.name} 副本`,
    pos: { x: node.pos.x + 40, y: node.pos.y + 40 },
    config: JSON.parse(JSON.stringify(node.config || {})),
    listeners: (node.listeners || []).map((l) => ({ ...l }))
  }
  nodes.value.push(copy)
  selectNode(copy)
  dirty.value = true
  recalcCanvas()
}

function ctxStartLink() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (!node) return
  selectNode(node)
  mode.value = 'link'
  pendingFrom.value = node
  ElMessage.info('已选起点，请点击目标节点完成连线')
}

async function ctxCopyId() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (!node) return
  try {
    await navigator.clipboard.writeText(node.id)
    ElMessage.success('节点 ID 已复制')
  } catch {
    await ElMessageBox.alert(node.id, '节点 ID', { confirmButtonText: '关闭' })
  }
}

function ctxDelete() {
  const node = contextMenu.value.node
  closeContextMenu()
  if (node) removeNode(node)
}

/* ---------- 连线右键菜单 ---------- */
function ctxEditEdge() {
  const edge = contextMenu.value.edge
  closeContextMenu()
  if (!edge) return
  propsCollapsed.value = false
  selectEdge(edge)
  nextTick(() => edgeConditionInputRef.value?.focus())
}

/** 在连线中点插入一个审批节点：删除原连线，重建「源→新节点→目标」两条连线 */
async function ctxInsertNode() {
  const edge = contextMenu.value.edge
  closeContextMenu()
  if (!edge) return
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return
  try {
    const { value } = await ElMessageBox.prompt(
      '将在该连线中间插入一个审批节点，原连线会替换为「源 → 新节点 → 目标」两条连线，流转条件保留在第一条上。',
      '插入节点',
      {
        confirmButtonText: '插入',
        cancelButtonText: '取消',
        inputValue: '新审批节点',
        inputPattern: /\S+/,
        inputErrorMessage: '节点名称不能为空'
      }
    )
    const name = String(value || '').trim()
    if (!name) return
    const fromCenter = nodeCenter(from)
    const toCenter = nodeCenter(to)
    const newNode: FlowNode = {
      id: genId('n'),
      type: 'approval',
      name,
      pos: {
        x: (fromCenter.x + toCenter.x) / 2 - NODE_W / 2,
        y: (fromCenter.y + toCenter.y) / 2 - NODE_H / 2
      },
      config: {},
      listeners: []
    }
    // 移除原连线，保留其配置到第一条新连线
    edges.value = edges.value.filter((e) => e.id !== edge.id)
    nodes.value.push(newNode)
    edges.value.push({
      id: genId('e'), from: edge.from, to: newNode.id,
      condition: edge.condition, defaultBranch: edge.defaultBranch,
      listeners: (edge.listeners || []).map((l) => ({ ...l }))
    })
    edges.value.push({ id: genId('e'), from: newNode.id, to: edge.to, condition: '', defaultBranch: false, listeners: [] })
    selectNode(newNode)
    dirty.value = true
    recalcCanvas()
    ElMessage.success('已插入节点，可继续在右侧配置办理人')
  } catch {
    // 用户取消
  }
}

function ctxReverseEdge() {
  const edge = contextMenu.value.edge
  closeContextMenu()
  if (!edge) return
  const exists = edges.value.some((e) => e.id !== edge.id && e.from === edge.to && e.to === edge.from)
  if (exists) {
    ElMessage.warning('反向连线已存在')
    return
  }
  // 反转后原目标节点成为新的出边起点：若它是任务节点且已有出边，反转会导致两条出边
  const newFrom = nodes.value.find((n) => n.id === edge.to)
  if (newFrom && isTaskNode(newFrom.type) && hasOutEdge(edge.to)) {
    ElMessage.warning('反转后目标审批/会签/或签节点会出现两条出边，已阻止；如需分支请用条件节点或并行网关')
    return
  }
  const oldFrom = edge.from
  edge.from = edge.to
  edge.to = oldFrom
  dirty.value = true
}

function ctxDeleteEdge() {
  const edge = contextMenu.value.edge
  closeContextMenu()
  if (!edge) return
  edges.value = edges.value.filter((e) => e.id !== edge.id)
  if (selectedType.value === 'edge' && selectedId.value === edge.id) clearSelection()
  dirty.value = true
}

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

/** 审批/会签/或签节点（任务节点）最多一条出边：多出边会被引擎当并行分叉，语义错误 */
function hasOutEdge(fromId: string) {
  return edges.value.some((e) => e.from === fromId)
}
function canAddOutEdge(fromId: string) {
  const from = nodes.value.find((n) => n.id === fromId)
  if (from && isTaskNode(from.type) && hasOutEdge(fromId)) {
    ElMessage.warning('审批/会签/或签节点只能有一条出边，多出边会作为并行分支处理；如需分支请用条件节点或并行网关')
    return false
  }
  return true
}

function addEdge(from: string, to: string) {
  const exists = edges.value.some((e) => e.from === from && e.to === to)
  if (exists) {
    ElMessage.warning('连线已存在')
    return
  }
  if (!canAddOutEdge(from)) return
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
function countEndNodes() {
  return nodes.value.filter((n) => n.type === 'end').length
}

/** 开始节点不可删；结束节点可删但至少保留一个 */
function canDeleteNode(node: FlowNode) {
  if (node.type === 'start') return false
  if (node.type === 'end' && countEndNodes() <= 1) return false
  return true
}

function removeNode(node: FlowNode) {
  if (!canDeleteNode(node)) {
    ElMessage.warning(node.type === 'end' ? '一个流程至少要有一个结束节点' : '开始节点不能删除')
    return
  }
  const id = node.id
  nodes.value = nodes.value.filter((n) => n.id !== id)
  edges.value = edges.value.filter((e) => e.from !== id && e.to !== id)
  if (selectedType.value === 'node' && selectedId.value === id) clearSelection()
  dirty.value = true
}

function removeSelectedNode() {
  if (!selectedNode.value) return
  removeNode(selectedNode.value)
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
/** 图形实际半宽/半高（事件是圆、网关是菱形，比任务框小） */
function anchorHalf(node: FlowNode) {
  if (isEvent(node.type)) return { hx: EVENT_SIZE / 2, hy: EVENT_SIZE / 2 }
  if (isGateway(node.type)) return { hx: GATEWAY_SIZE / 2, hy: GATEWAY_SIZE / 2 }
  return { hx: NODE_W / 2, hy: NODE_H / 2 }
}
/** 入边锚点沿入方向回退，给箭头留出可见间距，避免被节点边框盖住 */
const ARROW_GAP = 7
/**
 * 智能锚点：按两节点中心的相对方位选择「水平左右」或「垂直上下」出边。
 * 目标在右侧→右出左入；在左侧→左出右入；在下方→下出上入；在上方→上出下入。
 */
function edgeAnchors(edge: FlowEdge) {
  const from = nodes.value.find((n) => n.id === edge.from)
  const to = nodes.value.find((n) => n.id === edge.to)
  if (!from || !to) return null
  const c1 = nodeCenter(from)
  const c2 = nodeCenter(to)
  const dx = c2.x - c1.x
  const dy = c2.y - c1.y
  const horizontal = Math.abs(dx) >= Math.abs(dy)
  const fh = anchorHalf(from)
  const th = anchorHalf(to)
  let a: { x: number; y: number }
  let b: { x: number; y: number }
  let dir: number
  if (horizontal) {
    dir = dx >= 0 ? 1 : -1
    a = { x: c1.x + dir * fh.hx, y: c1.y }
    b = { x: c2.x - dir * (th.hx + ARROW_GAP), y: c2.y }
  } else {
    dir = dy >= 0 ? 1 : -1
    a = { x: c1.x, y: c1.y + dir * fh.hy }
    b = { x: c2.x, y: c2.y - dir * (th.hy + ARROW_GAP) }
  }
  return { a, b, horizontal, dir }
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
  const geo = edgeAnchors(edge)
  if (!geo) return ''
  const { a, b, horizontal, dir } = geo
  if (edgeStyle.value === 'straight') {
    return `M ${a.x} ${a.y} L ${b.x} ${b.y}`
  }
  // 曲线模式：沿主轴方向拉出控制柄，偏移量为两锚点间距的一半，走势自然不打结
  const gap = horizontal ? Math.abs(b.x - a.x) / 2 : Math.abs(b.y - a.y) / 2
  if (horizontal) {
    return `M ${a.x} ${a.y} C ${a.x + dir * gap} ${a.y}, ${b.x - dir * gap} ${b.y}, ${b.x} ${b.y}`
  }
  return `M ${a.x} ${a.y} C ${a.x} ${a.y + dir * gap}, ${b.x} ${b.y - dir * gap}, ${b.x} ${b.y}`
}
function edgeLabel(edge: FlowEdge) {
  const geo = edgeAnchors(edge)
  if (!geo) return { x: 0, y: 0 }
  return { x: (geo.a.x + geo.b.x) / 2, y: (geo.a.y + geo.b.y) / 2 - 12 }
}
/** 一键在「曲线 / 直线」之间切换所有连线 */
function toggleEdgeStyle() {
  edgeStyle.value = edgeStyle.value === 'curve' ? 'straight' : 'curve'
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

/** 审批节点仅支持单人：校验是否残留 role:code 或逗号多用户 */
function validateApprovalAssignees(): string | null {
  for (const node of nodes.value) {
    if (node.type !== 'approval') continue
    const raw = String(node.config?.assignee ?? '').trim()
    if (!raw) continue // 空由后端"未配置办理人"校验拦截
    if (raw.startsWith('role:') || raw.includes(',')) {
      return `审批节点「${node.name}」只能配置一个办理人；如需多人请改用会签或或签节点。`
    }
  }
  return null
}

async function handleSave() {
  if (saving.value || !currentKey.value) return
  const invalid = validateApprovalAssignees()
  if (invalid) {
    ElMessage.warning(invalid)
    return
  }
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
  document.addEventListener('click', onDocClick)
  document.addEventListener('contextmenu', onDocClick)
  document.addEventListener('keydown', onDocKeydown)
})

onUnmounted(() => {
  document.removeEventListener('click', onDocClick)
  document.removeEventListener('contextmenu', onDocClick)
  document.removeEventListener('keydown', onDocKeydown)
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
  pointer-events: none;
}

/* 透明粗热区：细线难以点中，扩大命中范围承载点击与右键 */
.edge-hit {
  fill: none;
  stroke: transparent;
  stroke-width: 14;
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
  .edge-group:hover .edge-path {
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
  /* 右侧留白，避免表单内容紧贴垂直滚动条 */
  padding-right: var(--radish-space-2);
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

/* ---------- 节点右键菜单 ---------- */
.ctx-menu {
  position: fixed;
  z-index: 2000;
  min-width: 160px;
  padding: var(--radish-space-1);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border);
  border-radius: var(--radish-radius);
  box-shadow: var(--radish-shadow-hover);
}

.ctx-menu__head {
  padding: var(--radish-space-1) var(--radish-space-2);
  margin-bottom: var(--radish-space-1);
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  border-bottom: 1px solid var(--radish-border-light);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ctx-menu__item {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  width: 100%;
  padding: var(--radish-space-1) var(--radish-space-2);
  font-size: var(--radish-font-sm);
  color: var(--radish-text-regular);
  text-align: left;
  cursor: pointer;
  background: transparent;
  border: none;
  border-radius: var(--radish-radius-sm);
  transition: color var(--radish-transition), background-color var(--radish-transition);
}

.ctx-menu__item .el-icon {
  flex: 0 0 auto;
  font-size: var(--radish-font-base);
  color: var(--radish-text-secondary);
}

@media (hover: hover) {
  .ctx-menu__item:hover:not(:disabled) {
    color: var(--radish-primary);
    background: var(--radish-fill);
  }

  .ctx-menu__item:hover:not(:disabled) .el-icon {
    color: var(--radish-primary);
  }
}

.ctx-menu__item.is-danger {
  color: var(--radish-danger);
}

.ctx-menu__item.is-danger .el-icon {
  color: var(--radish-danger);
}

@media (hover: hover) {
  .ctx-menu__item.is-danger:hover:not(:disabled) {
    color: var(--radish-danger);
    background: var(--radish-danger-light);
  }
}

.ctx-menu__item:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.ctx-menu__divider {
  height: 1px;
  margin: var(--radish-space-1) 0;
  background: var(--radish-border-light);
}
</style>
