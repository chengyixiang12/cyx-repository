<template>
  <el-dialog :title="isAdd ? '新增行政区划' : '编辑行政区划'" v-model="visible" width="600px" :close-on-click-modal="false"
    :before-close="handleClose">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top" class="scrollable-form">
        <el-form-item label="上级区划" prop="parentId">
          <el-tree-select v-model="formData.parentId" :data="parentOptions" node-key="id" check-strictly lazy
            :load="loadParentNode" :props="treeSelectProps" clearable placeholder="不选则为顶级区划" style="width: 100%;" />
          <div class="form-tip">层级由上级自动计算：顶级为 1 级（省级），最多 5 级（村/社区）</div>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="区划名称" prop="name">
              <el-input v-model="formData.name" placeholder="如：东城区" maxlength="64" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="区划编码" prop="code">
              <el-input v-model="formData.code" placeholder="6/9/12 位数字，如 110101" maxlength="12" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="简称 / 别名" prop="shortName">
              <el-input v-model="formData.shortName" placeholder="如：北京" maxlength="32" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sortOrder">
              <el-input-number v-model="formData.sortOrder" :min="0" :step="1" :precision="0" controls-position="right"
                style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="经度" prop="longitude">
              <el-input-number v-model="formData.longitude" :min="-180" :max="180" :precision="6" :step="0.000001"
                :controls="false" placeholder="如：116.416357" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="纬度" prop="latitude">
              <el-input-number v-model="formData.latitude" :min="-90" :max="90" :precision="6" :step="0.000001"
                :controls="false" placeholder="如：39.928353" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="状态" prop="status">
          <el-switch v-model="formData.status" :active-value="1" :inactive-value="0" active-text="启用"
            inactive-text="停用" inline-prompt />
        </el-form-item>

        <el-form-item label="备注" prop="remark">
          <el-input v-model="formData.remark" type="textarea" :rows="2" maxlength="255" show-word-limit
            placeholder="可选" />
        </el-form-item>
      </el-form>
    </div>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="submitLoading" :disabled="submitLoading" @click="submitForm">确定</el-button>
    </template>
  </el-dialog>
</template>

<script lang="ts" setup>
import { ref, onMounted } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { getRegionApi, getRegionChildrenApi } from '@/api/region'
import type { RegionTreeVO, RegionFormModel } from '@/types/region'

interface FatherParam {
  isAdd?: boolean
  regionId?: string | null
  /** 新增下级时的默认上级 id */
  defaultParentId?: string | null
  /** 默认上级名称（懒加载树未加载该节点时用于回显名称，避免显示 id） */
  defaultParentName?: string | null
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: RegionFormModel) => Promise<void> | void
}

const props = withDefaults(defineProps<FatherParam>(), {
  isAdd: false,
  regionId: null,
  defaultParentId: null,
  defaultParentName: null,
  onSubmit: undefined,
})
const visible = defineModel<boolean>('visible', { default: false })
const formRef = ref<FormInstance>()
const submitLoading = ref(false)
const formData = ref<RegionFormModel>({
  id: null,
  name: '',
  code: '',
  shortName: null,
  parentId: null,
  longitude: null,
  latitude: null,
  sortOrder: 0,
  status: 1,
  remark: null,
})

const parentOptions = ref<RegionTreeVO[]>([])
/** 编辑模式下详情返回的父级名称，用于上级节点回显 */
const editParentName = ref<string | null>(null)
const treeSelectProps = {
  label: 'name',
  children: 'children',
  isLeaf: (data: RegionTreeVO) => !data.hasChildren,
}

const rules: FormRules = {
  name: [{ required: true, message: '请输入区划名称', trigger: 'blur' }],
  code: [
    { required: true, message: '请输入区划编码', trigger: 'blur' },
    { pattern: /^\d{6}(\d{3}){0,2}$/, message: '区划编码须为 6、9 或 12 位数字', trigger: 'blur' },
  ],
}

const handleClose = () => {
  visible.value = false
}

const submitForm = async () => {
  if (submitLoading.value) return
  submitLoading.value = true
  try {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return
    await props.onSubmit?.({ ...formData.value, parentId: formData.value.parentId || null })
  } finally {
    submitLoading.value = false
  }
}

// 编辑模式：回显详情
const loadRegion = async () => {
  if (props.isAdd || !props.regionId) return
  const res = await getRegionApi(props.regionId)
  editParentName.value = res.parentName ?? null
  formData.value = {
    id: res.id,
    name: res.name,
    code: res.code,
    shortName: res.shortName ?? null,
    parentId: res.parentId ?? null,
    longitude: res.longitude ?? null,
    latitude: res.latitude ?? null,
    sortOrder: res.sortOrder ?? 0,
    status: res.status ?? 1,
    remark: res.remark ?? null,
  }
}

/**
 * 树是懒加载的，默认上级节点往往还没加载进树，el-tree-select 找不到节点时会把 value
 * （id）原样显示。这里注入一个同名节点，让选中项回显为名称而不是 id。
 * 节点标记为 hasChildren=true 且是可懒加载的临时节点，展开时 loadParentNode 会按
 * node.data.id 正常加载它的下级，不影响继续改选上级。
 */
const injectPresetParent = (id: string, name: string | null | undefined) => {
  if (!id || parentOptions.value.some(item => item.id === id)) return
  parentOptions.value.unshift({
    id,
    code: '',
    name: name || id,
    level: 0,
    status: 1,
    hasChildren: true,
  })
}

// 上级区划懒加载；排除自身，避免误选
const filterSelf = (list: RegionTreeVO[]) => list.filter(item => item.id !== props.regionId)

const loadParentNode = async (node: any, resolve: (data: RegionTreeVO[]) => void) => {
  try {
    const parentId = node?.level ? (node.data?.id ?? null) : null
    const list = (await getRegionChildrenApi(parentId)) || []
    resolve(filterSelf(list))
  } catch (error) {
    console.error('加载上级区划失败:', error)
    resolve([])
  }
}

const loadRootOptions = async () => {
  try {
    const list = (await getRegionChildrenApi(null)) || []
    parentOptions.value = filterSelf(list)
  } catch (error) {
    console.error('加载上级区划失败:', error)
  }
}

onMounted(async () => {
  if (props.isAdd && props.defaultParentId) {
    formData.value.parentId = props.defaultParentId
  }
  await loadRegion()
  await loadRootOptions()
  // 加载根节点后再注入预设上级，避免被 loadRootOptions 覆盖
  if (props.isAdd && props.defaultParentId) {
    injectPresetParent(props.defaultParentId, props.defaultParentName)
  } else if (!props.isAdd && formData.value.parentId) {
    injectPresetParent(formData.value.parentId, editParentName.value)
  }
})
</script>

<style scoped>
.form-tip {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  line-height: 1.5;
  margin-top: var(--radish-space-1);
}

/* 仅本弹窗: 加大表单各行上下间距。
   全局 .scrollable-form .el-form-item 被所有弹窗共用, 不能改, 这里局部覆盖。 */
.scrollable-form :deep(.el-form-item) {
  margin-bottom: var(--radish-space-6);
}
.scrollable-form :deep(.el-form-item:last-child) {
  margin-bottom: 0;
}
/* 双列 el-row 内的 form-item 命中 :last-child 被清零, 行间实际没有间距, 这里补上 */
.scrollable-form :deep(.el-row) {
  margin-bottom: var(--radish-space-6);
}
</style>
