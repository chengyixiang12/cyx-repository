<template>
  <el-dialog :title="isAdd ? '新增菜单' : '编辑菜单'" v-model="visible" width="50vw" :close-on-click-modal="false"
    :before-close="handleClose">
    <div class="dialog-body-wrapper">
      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top"
        class="scrollable-form dialog-form-grid">
        <el-form-item label="名称" prop="name">
          <el-input v-model="formData.name" placeholder="请输入菜单名称" />
        </el-form-item>

        <el-form-item label="路由" prop="path">
          <el-input v-model="formData.path" placeholder="请输入菜单路径" />
        </el-form-item>

        <el-form-item label="组件" prop="component" v-if="showComponent">
          <el-input v-model="formData.component" placeholder="请输入组件路径" />
        </el-form-item>

        <el-form-item label="类型" prop="type">
          <el-select v-model="formData.type" placeholder="请选择菜单类型" style="width: 100%" @change="handleTypeChange">
            <el-option v-for="(label, value) in menuTypeMap" :key="value" :label="label" :value="value" />
          </el-select>
        </el-form-item>

        <el-form-item label="父级菜单" prop="parentId" v-if="!isTopLevelType(formData.type)">
          <el-cascader v-model="formData.parentId" :options="menuParentData" :props="cascaderProps"
            placeholder="请选择父级菜单" style="width: 100%" clearable filterable />
        </el-form-item>

        <el-form-item label="排序" prop="sortOrder">
          <el-input v-model="formData.sortOrder" type="number" @input="handleSortInput" placeholder="请填写序号" />
        </el-form-item>

        <el-form-item label="图标" prop="icon">
          <el-input v-model="formData.icon" placeholder="输入Element Plus图标名称，如：Edit、Search、User" clearable>
            <template #prefix>
              <el-icon v-if="formData.icon">
                <component :is="getIconComponent(formData.icon)" />
              </el-icon>
            </template>
          </el-input>
          <div class="icon-tips">
            <p><el-link href="https://element-plus.org/en-US/component/icon.html" target="_blank">Element
              Plus图标文档</el-link></p>
          </div>
        </el-form-item>

        <el-form-item label="显示状态" prop="visible">
          <el-radio-group v-model="formData.visible">
            <el-radio :value="1">显示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item prop="quickEntryFlag">
          <template #label>
            <span class="form-label-with-tip">
              快捷入口
              <el-tooltip content="开启后该菜单会显示在首页快捷入口中" placement="top">
                <el-icon class="label-tip-icon"><QuestionFilled /></el-icon>
              </el-tooltip>
            </span>
          </template>
          <el-radio-group v-model="formData.quickEntryFlag">
            <el-radio :value="1">展示</el-radio>
            <el-radio :value="0">不展示</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="formData.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="备注" prop="remark" class="form-field-full">
          <el-input v-model="formData.remark" type="textarea" placeholder="请输入备注" :rows="3" />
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
import { computed, onMounted, ref } from 'vue'
import type { Component } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { GetMenuVO, GetSelectMenuVO } from '@/types/menu'
import { getMenuApi, getSelectMenu } from '@/api/menu'
import { getDictMapApi } from '@/api/dictData'
import { MENU_TYPE, MENU_TYPE_DICT, TOP_LEVEL_MENU_TYPES } from '@/config/systemConfig'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { QuestionFilled } from '@element-plus/icons-vue'

const iconsMap = new Map()

// 初始化图标映射（支持多种格式的图标名称）
Object.entries(ElementPlusIconsVue).forEach(([key, component]) => {
  // 原始名称：Edit (保持原样)
  iconsMap.set(key, component)

  // 小写格式：edit
  iconsMap.set(key.toLowerCase(), component)

  // 移除Icon后缀：EditIcon → Edit
  const withoutIcon = key.replace(/icon$/i, '')
  if (withoutIcon !== key) {
    iconsMap.set(withoutIcon, component)
    iconsMap.set(withoutIcon.toLowerCase(), component)
  }

  // 支持el-icon-前缀：el-icon-edit
  iconsMap.set(`el-icon-${key.toLowerCase()}`, component)
})

interface FatherParam {
  isAdd?: boolean;
  menuId?: string;
  type?: string;
  /** 保存处理函数；提交期间弹窗等待其完成，防止重复点击 */
  onSubmit?: (data: any) => Promise<void> | void;
}

const props = withDefaults(defineProps<FatherParam>(), {
  isAdd: false,
  menuId: '',
  type: '',
  onSubmit: undefined,
})

const visible = defineModel<boolean>('visible', { default: false })

const formRef = ref<FormInstance>()
const submitLoading = ref(false)
const menuTypeMap = ref<Record<string, string>>({})
const formData = ref<GetMenuVO>({
  id: '',
  parentId: '',
  name: '',
  path: '',
  component: '',
  icon: '',
  type: MENU_TYPE.DIRECTORY,
  sortOrder: null,
  status: 1,
  visible: 1,
  quickEntryFlag: 0,
  remark: '',
})

// 初始验证规则
const rules: FormRules = {
  name: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  path: [{ required: true, message: '请输入菜单路径', trigger: 'blur' }],
  type: [{ required: true, message: '请选择类型', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'blur' }],
  visible: [{ required: true, message: '请选择显示状态', trigger: 'blur' }],
  parentId: [{ required: true, message: '请选择父级菜单', trigger: 'change' }],
}

const menuParentData = ref<GetSelectMenuVO[]>([])

const cascaderProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  disabled: 'disabled',
  expandTrigger: 'hover',
  checkStrictly: true,
  emitPath: false,
}

const isTopLevelType = (type: string) => TOP_LEVEL_MENU_TYPES.includes(type)

// 模块与目录仅作为导航层级，不需要填写页面组件
const showComponent = computed(
  () => formData.value.type !== MENU_TYPE.MODULE && formData.value.type !== MENU_TYPE.DIRECTORY
)

// 加载菜单类型字典（仅展示启用项），默认选中第一个启用类型
const loadMenuTypeDict = async () => {
  try {
    menuTypeMap.value = await getDictMapApi(MENU_TYPE_DICT) || {}
    if (!props.menuId && !menuTypeMap.value[formData.value.type]) {
      const firstType = Object.keys(menuTypeMap.value)[0]
      if (firstType) {
        formData.value.type = firstType
      }
    }
  } catch (error) {
    console.error('加载菜单类型字典失败:', error)
  }
}

// 加载父级菜单级联树（后端已按当前菜单类型剪枝并标记不可选节点）
const loadParentMenuTree = async (type: string) => {
  if (isTopLevelType(type)) {
    menuParentData.value = []
    return
  }
  menuParentData.value = await getSelectMenu(type)
}

const getIconComponent = (iconName: string): Component | null => {
  if (!iconName) return null

  // 去除前后空格
  const trimmedName = iconName.trim();

  // 直接查找（支持多种格式）
  return iconsMap.get(trimmedName) ||
    iconsMap.get(trimmedName.toLowerCase()) ||
    null
}

// 监听类型变化，处理父级菜单逻辑
const handleTypeChange = () => {
  formData.value.parentId = ''
  if (!showComponent.value) {
    formData.value.component = ''
  }

  // 动态修改验证规则
  if (isTopLevelType(formData.value.type)) {
    // 顶级类型不需要校验父级菜单
    delete rules.parentId
    formRef.value?.clearValidate('parentId')
  } else {
    // 非顶级类型，设置父级菜单为必填项
    rules.parentId = [{ required: true, message: '请选择父级菜单', trigger: 'change' }]
  }

  // 非顶级类型，按新类型重新加载父级级联树
  loadParentMenuTree(formData.value.type)
}

const submitForm = async () => {
  if (submitLoading.value) return
  submitLoading.value = true
  try {
    const valid = await formRef.value?.validate().catch(() => false)
    if (!valid) return
    if (!showComponent.value) {
      formData.value.component = ''
    }
    await props.onSubmit?.(formData.value)
  } finally {
    submitLoading.value = false
  }
}

const getMenu = async () => {
  if (props.menuId) {
    const menuInfo = await getMenuApi(props.menuId)
    formData.value = menuInfo
  }
  await loadParentMenuTree(formData.value.type)
}

// 处理关闭事件
const handleClose = () => {
  visible.value = false
}

// 排序表单输入校验
const handleSortInput = (value: string) => {
  // 替换掉所有非数字的字符，只保留数字
  const numericValue = value.replace(/\D/g, '')
  // 如果有输入，且转成了数字
  if (numericValue) {
    formData.value.sortOrder = parseInt(numericValue, 10)
  } else {
    formData.value.sortOrder = null
  }
}

onMounted(async () => {
  await loadMenuTypeDict()
  await getMenu()
})
</script>

<style scoped>
.form-label-with-tip {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.label-tip-icon {
  color: var(--radish-text-placeholder);
  cursor: help;
}
</style>
