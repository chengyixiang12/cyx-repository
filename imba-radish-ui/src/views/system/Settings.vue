<template>
  <div class="settings-page" v-loading="loading">
    <!-- 页面头部 -->
    <div class="settings-head">
      <span class="settings-head__badge">
        <el-icon>
          <Setting />
        </el-icon>
      </span>
      <div class="settings-head__text">
        <h2>系统设置</h2>
        <p>系统品牌与基础信息，保存后全站立即生效，无需重新构建前端</p>
      </div>
      <div class="settings-head__actions">
        <el-button @click="openCreateDialog">新增配置项</el-button>
        <el-button :disabled="!dirty || saving" @click="handleReset">重置</el-button>
        <el-button type="primary" :loading="saving" :disabled="!dirty || loading" @click="handleSave">保存修改</el-button>
      </div>
    </div>

    <div class="settings-layout">
      <!-- 左侧：按分组动态渲染的表单 -->
      <div class="settings-main">
        <el-form v-if="groups.length" ref="formRef" :model="formValues" :rules="rules" label-position="top"
          class="settings-form" @submit.prevent>
          <el-tabs v-model="activeGroup" class="settings-tabs">
            <el-tab-pane v-for="group in groups" :key="group.code" :name="group.code" :label="group.name">
              <section class="settings-card">
                <div class="settings-card__body">
                  <el-form-item v-for="item in group.items" :key="item.key" :prop="item.status === STATUS_ENABLED ? item.key : undefined">
                    <template #label>
                      <span class="field-label">{{ item.label }}</span>
                      <code class="field-key">{{ item.key }}</code>
                      <span v-if="item.status !== STATUS_ENABLED" class="field-status">已停用</span>
                    </template>

                    <el-input v-if="item.type === VALUE_TYPE_STRING" v-model="formValues[item.key]" :maxlength="item.maxLength"
                      :placeholder="item.placeholder" :show-word-limit="item.maxLength > 0" :disabled="item.status !== STATUS_ENABLED"
                      clearable class="field-input" />
                    <el-input v-else-if="item.type === VALUE_TYPE_NUMBER" v-model="formValues[item.key]"
                      :placeholder="item.placeholder" :disabled="item.status !== STATUS_ENABLED" clearable class="field-input" />
                    <el-switch v-else-if="item.type === VALUE_TYPE_BOOLEAN" v-model="formValues[item.key]" active-value="true"
                      inactive-value="false" :disabled="item.status !== STATUS_ENABLED" />
                    <el-input v-else v-model="formValues[item.key]" :placeholder="item.placeholder"
                      :disabled="item.status !== STATUS_ENABLED" clearable class="field-input" />

                    <div class="field-meta">
                      <div v-if="item.description" class="field-desc">{{ item.description }}</div>
                      <div class="field-actions">
                        <el-button link type="primary" size="small" @click="openEditDialog(item)">编辑</el-button>
                        <el-button link size="small" @click="handleToggleStatus(item)">
                          {{ item.status === STATUS_ENABLED ? '停用' : '启用' }}
                        </el-button>
                      </div>
                    </div>
                  </el-form-item>
                  <el-empty v-if="!group.items.length" :image-size="60"
                    description="该分组暂无配置项，点击右上角「新增配置项」添加" />
                </div>
              </section>
            </el-tab-pane>
          </el-tabs>
        </el-form>
        <el-empty v-else-if="!loading" :description="`暂无分组，请先在「字典管理」的 ${CONFIG_GROUP_DICT_TYPE} 中添加分组`" />
      </div>

      <!-- 右侧：品牌效果实时预览 -->
      <aside class="settings-preview">
        <div class="preview-card">
          <div class="preview-card__title">
            <span class="preview-card__dot" />
            实时预览
          </div>

          <div class="preview-brand">
            <div class="preview-brand__logo">{{ preview.logoText }}</div>
            <div class="preview-brand__text">
              <div class="preview-brand__name">{{ preview.name }}</div>
              <div class="preview-brand__slogan">{{ preview.slogan || '—' }}</div>
            </div>
          </div>

          <div class="preview-list">
            <div class="preview-row">
              <span class="preview-row__label">浏览器标签标题</span>
              <span class="preview-row__value">{{ preview.name }}</span>
            </div>
            <div class="preview-row">
              <span class="preview-row__label">主界面页脚</span>
              <span class="preview-row__value">{{ preview.footerText || '（不显示页脚文案）' }}</span>
            </div>
            <div class="preview-row">
              <span class="preview-row__label">登录页欢迎语</span>
              <span class="preview-row__value">{{ preview.welcomeText || '—' }}</span>
            </div>
          </div>

          <p class="preview-tip">文案中的 {name} 会自动替换为上方填写的系统名称</p>
        </div>
      </aside>
    </div>

    <!-- 新增 / 编辑配置项弹窗 -->
    <el-dialog v-model="itemDialogVisible" :title="itemDialogMode === 'create' ? '新增配置项' : '编辑配置项'"
      width="640px" destroy-on-close>
      <el-form ref="itemFormRef" :model="itemForm" :rules="itemFormRules" label-position="top">
        <div class="dialog-grid">
          <el-form-item label="配置键" prop="configKey">
            <el-input v-model="itemForm.configKey" :disabled="itemDialogMode === 'edit'"
              placeholder="如 app.copyright" />
          </el-form-item>
          <el-form-item label="显示名" prop="configLabel">
            <el-input v-model="itemForm.configLabel" placeholder="如 版权信息" />
          </el-form-item>
          <el-form-item label="系统配置分组" prop="configGroup">
            <el-select v-model="itemForm.configGroup" class="dialog-field" placeholder="请选择分组"
              @change="handleGroupChange">
              <el-option v-for="(name, code) in groupDict" :key="code" :label="name" :value="code" />
            </el-select>
            <div v-if="!groupOptions.length" class="dialog-group-tip">
              请先在「字典管理」的 {{ CONFIG_GROUP_DICT_TYPE }} 字典类型中添加分组
            </div>
          </el-form-item>
          <el-form-item label="值类型" prop="valueType">
            <el-select v-model="itemForm.valueType" class="dialog-field">
              <el-option label="文本" :value="VALUE_TYPE_STRING" />
              <el-option label="数字" :value="VALUE_TYPE_NUMBER" />
              <el-option label="布尔" :value="VALUE_TYPE_BOOLEAN" />
            </el-select>
          </el-form-item>
          <el-form-item label="排序号">
            <el-input-number v-model="itemForm.sortOrder" :min="0" class="dialog-field" />
          </el-form-item>
          <el-form-item label="默认值">
            <el-input v-model="itemForm.defaultValue" placeholder="配置值为空时兜底" />
          </el-form-item>
          <el-form-item v-if="itemDialogMode === 'create'" label="初始值">
            <el-input v-model="itemForm.configValue" placeholder="留空则使用默认值" />
          </el-form-item>
          <el-form-item label="最大字符数">
            <el-input-number v-model="itemForm.maxLength" :min="0" class="dialog-field" />
          </el-form-item>
          <el-form-item label="状态">
            <el-select v-model="itemForm.status" class="dialog-field">
              <el-option label="启用" :value="STATUS_ENABLED" />
              <el-option label="停用" :value="STATUS_DISABLED" />
            </el-select>
          </el-form-item>
        </div>

        <div class="dialog-switches">
          <el-form-item label="是否必填">
            <el-switch v-model="itemForm.required" />
          </el-form-item>
          <el-form-item label="允许匿名读取（仍需代码白名单放行）">
            <el-switch v-model="itemForm.publicVisible" />
          </el-form-item>
        </div>

        <el-form-item label="配置项说明">
          <el-input v-model="itemForm.description" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="输入框占位提示">
          <el-input v-model="itemForm.placeholder" />
        </el-form-item>
        <p class="dialog-tip">提示：分组选项来自字典 {{ CONFIG_GROUP_DICT_TYPE }}，新增分组请先到「字典管理」添加；新增配置项若要在页面或接口中真正生效，还需有对应代码读取该配置键。</p>
      </el-form>
      <template #footer>
        <el-button @click="itemDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="itemSaving" @click="handleItemSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { Setting } from '@element-plus/icons-vue'
import type { FormInstance, FormItemRule, FormRules } from 'element-plus'
import { getDictMapApi } from '@/api/dictData'
import {
  createSystemConfigItemApi,
  getSystemConfigListApi,
  saveSystemConfigsApi,
  updateSystemConfigItemApi
} from '@/api/systemConfig'
import type { SaveSystemConfigItemDTO, SystemConfigItemVO } from '@/types/systemConfig'
import { loadAppConfig, resolveTemplate } from '@/config/app'
import {
  CONFIG_GROUP_DICT_TYPE,
  CONFIG_KEY_PATTERN,
  CONFIG_LABEL_MAX_LENGTH,
  DEFAULT_LOGO_TEXT,
  STATUS_DISABLED,
  STATUS_ENABLED,
  SYSTEM_CONFIG_KEYS,
  VALUE_TYPE_BOOLEAN,
  VALUE_TYPE_NUMBER,
  VALUE_TYPE_STRING
} from '@/config/systemConfig'

interface ConfigGroup {
  code: string
  name: string
  items: SystemConfigItemVO[]
}

const formRef = ref<FormInstance>()
const itemFormRef = ref<FormInstance>()
const loading = ref(false)
const saving = ref(false)
const itemSaving = ref(false)
const itemDialogVisible = ref(false)
const itemDialogMode = ref<'create' | 'edit'>('create')
const items = ref<SystemConfigItemVO[]>([])
const groupDict = ref<Record<string, string>>({})
const activeGroup = ref('')
const formValues = reactive<Record<string, string>>({})
const savedValues = ref<Record<string, string>>({})

const emptyItemForm = (): SaveSystemConfigItemDTO => ({
  id: undefined,
  configKey: '',
  configLabel: '',
  configGroup: '',
  configGroupName: '',
  valueType: VALUE_TYPE_STRING,
  defaultValue: '',
  configValue: '',
  sortOrder: 0,
  required: false,
  maxLength: 0,
  publicVisible: false,
  description: '',
  placeholder: '',
  status: STATUS_ENABLED
})
const itemForm = reactive<SaveSystemConfigItemDTO>(emptyItemForm())

const groupOptions = computed(() => Object.entries(groupDict.value).map(([code, name]) => ({ code, name })))

const resolveGroupName = (code?: string, fallback?: string): string =>
  (code ? groupDict.value[code] : '') || fallback || code || ''

// 字典中的每个分组都对应一个标签页；字典外的历史分组兜底排在最后
const groups = computed<ConfigGroup[]>(() => {
  const map = new Map<string, ConfigGroup>()
  for (const [code, name] of Object.entries(groupDict.value)) {
    map.set(code, { code, name, items: [] })
  }
  for (const item of items.value) {
    let group = map.get(item.group)
    if (!group) {
      group = { code: item.group, name: resolveGroupName(item.group, item.groupName), items: [] }
      map.set(item.group, group)
    }
    group.items.push(item)
  }
  return Array.from(map.values())
})

watch(groups, (list) => {
  if (!list.some((group) => group.code === activeGroup.value)) {
    activeGroup.value = list[0]?.code || ''
  }
}, { immediate: true })

const rules = computed<FormRules>(() => {
  const result: Record<string, FormItemRule[]> = {}
  for (const item of items.value) {
    if (item.status !== STATUS_ENABLED) continue
    const fieldRules: FormItemRule[] = []
    if (item.required) {
      fieldRules.push({ required: true, message: `请输入${item.label}`, trigger: 'blur' })
    }
    if (item.maxLength > 0) {
      fieldRules.push({ max: item.maxLength, message: `${item.label}不能超过 ${item.maxLength} 个字符`, trigger: 'blur' })
    }
    if (fieldRules.length) {
      result[item.key] = fieldRules
    }
  }
  return result
})

const itemFormRules = computed<FormRules>(() => ({
  configKey: [
    { required: true, message: '请输入配置键', trigger: 'blur' },
    { pattern: CONFIG_KEY_PATTERN, message: '以字母开头，仅允许字母、数字、点、下划线或短横线', trigger: 'blur' }
  ],
  configLabel: [
    { required: true, message: '请输入显示名', trigger: 'blur' },
    { max: CONFIG_LABEL_MAX_LENGTH, message: `显示名不能超过 ${CONFIG_LABEL_MAX_LENGTH} 个字符`, trigger: 'blur' }
  ],
  configGroup: [{ required: true, message: '请选择系统配置分组', trigger: 'change' }],
  valueType: [{ required: true, message: '请选择值类型', trigger: 'change' }]
}))

const dirty = computed(() => items.value.some(
  (item) => item.status === STATUS_ENABLED && (formValues[item.key] ?? '') !== (savedValues.value[item.key] ?? '')
))

const preview = computed(() => {
  const name = (formValues[SYSTEM_CONFIG_KEYS.APP_NAME] || '').trim() || '未命名系统'
  const logoRaw = (formValues[SYSTEM_CONFIG_KEYS.APP_LOGO_TEXT] || '').trim()
  return {
    name,
    logoText: logoRaw || Array.from(name)[0] || DEFAULT_LOGO_TEXT,
    slogan: (formValues[SYSTEM_CONFIG_KEYS.APP_SLOGAN] || '').trim(),
    footerText: resolveTemplate((formValues[SYSTEM_CONFIG_KEYS.APP_FOOTER_TEXT] || '').trim(), name),
    welcomeText: resolveTemplate((formValues[SYSTEM_CONFIG_KEYS.APP_WELCOME_TEXT] || '').trim(), name)
  }
})

const loadGroupDict = async () => {
  try {
    groupDict.value = await getDictMapApi(CONFIG_GROUP_DICT_TYPE) || {}
  } catch (error) {
    console.error('获取系统配置分组字典失败:', error)
    groupDict.value = {}
  }
}

const handleGroupChange = (code: string) => {
  itemForm.configGroupName = groupDict.value[code] || ''
}

const loadConfig = async () => {
  loading.value = true
  try {
    const list = await getSystemConfigListApi()
    items.value = list || []
    const next: Record<string, string> = {}
    for (const item of items.value) {
      next[item.key] = item.value ?? ''
    }
    for (const key of Object.keys(formValues)) {
      delete formValues[key]
    }
    Object.assign(formValues, next)
    savedValues.value = { ...next }
    formRef.value?.clearValidate()
  } catch (error) {
    console.error('获取系统配置失败:', error)
  } finally {
    loading.value = false
  }
}

const handleReset = () => {
  for (const item of items.value) {
    formValues[item.key] = savedValues.value[item.key] ?? ''
  }
  formRef.value?.clearValidate()
}

const handleSave = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  const activeItems = items.value.filter((item) => item.status === STATUS_ENABLED)
  saving.value = true
  try {
    const values: Record<string, string> = {}
    for (const item of activeItems) {
      values[item.key] = (formValues[item.key] ?? '').trim()
    }
    await saveSystemConfigsApi({ values })
    Object.assign(formValues, values)
    savedValues.value = { ...values }
    // 保存成功后刷新运行时品牌配置，标题/顶栏/页脚等立即生效
    await loadAppConfig()
  } catch (error) {
    console.error('保存系统配置失败:', error)
  } finally {
    saving.value = false
  }
}

const openCreateDialog = () => {
  itemDialogMode.value = 'create'
  const firstGroup = groupOptions.value[0]
  Object.assign(itemForm, emptyItemForm(), {
    configGroup: firstGroup?.code || '',
    configGroupName: firstGroup?.name || ''
  })
  itemDialogVisible.value = true
}

const openEditDialog = (item: SystemConfigItemVO) => {
  itemDialogMode.value = 'edit'
  Object.assign(itemForm, {
    id: item.id,
    configKey: item.key,
    configLabel: item.label,
    configGroup: item.group,
    configGroupName: resolveGroupName(item.group, item.groupName),
    valueType: item.type,
    defaultValue: item.defaultValue || '',
    configValue: '',
    sortOrder: item.sort,
    required: item.required,
    maxLength: item.maxLength,
    publicVisible: item.publicVisible,
    description: item.description || '',
    placeholder: item.placeholder || '',
    status: item.status
  })
  itemDialogVisible.value = true
}

const handleItemSubmit = async () => {
  const valid = await itemFormRef.value?.validate().catch(() => false)
  if (!valid) return
  itemForm.configGroupName = resolveGroupName(itemForm.configGroup, itemForm.configGroupName)
  itemSaving.value = true
  try {
    if (itemDialogMode.value === 'create') {
      await createSystemConfigItemApi({ ...itemForm, id: undefined })
    } else {
      await updateSystemConfigItemApi({ ...itemForm })
    }
    itemDialogVisible.value = false
    activeGroup.value = itemForm.configGroup
    await loadConfig()
    await loadAppConfig()
  } catch (error) {
    console.error('保存系统配置项失败:', error)
  } finally {
    itemSaving.value = false
  }
}

const handleToggleStatus = async (item: SystemConfigItemVO) => {
  const nextStatus = item.status === STATUS_ENABLED ? STATUS_DISABLED : STATUS_ENABLED
  try {
    await updateSystemConfigItemApi({
      id: item.id,
      configKey: item.key,
      configLabel: item.label,
      configGroup: item.group,
      configGroupName: resolveGroupName(item.group, item.groupName),
      valueType: item.type,
      defaultValue: item.defaultValue || '',
      sortOrder: item.sort,
      required: item.required,
      maxLength: item.maxLength,
      publicVisible: item.publicVisible,
      description: item.description || '',
      placeholder: item.placeholder || '',
      status: nextStatus
    })
    await loadConfig()
    await loadAppConfig()
  } catch (error) {
    console.error('切换配置项状态失败:', error)
  }
}

onMounted(() => {
  void loadGroupDict()
  void loadConfig()
})
</script>

<style scoped>
.settings-page {
  padding: var(--radish-space-6);
}

/* ---------- 页面头部 ---------- */
.settings-head {
  display: flex;
  align-items: center;
  gap: var(--radish-space-3);
  margin-bottom: var(--radish-space-5);
}

.settings-head__badge {
  width: 36px;
  height: 36px;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-lg);
  color: var(--radish-on-brand);
  background: var(--radish-primary);
  border-radius: var(--radish-radius-lg);
  box-shadow: var(--radish-primary-shadow);
}

.settings-head__text h2 {
  margin: 0;
  font-size: var(--radish-font-xl);
  font-weight: var(--radish-weight-semibold);
  line-height: var(--radish-leading-tight);
  color: var(--radish-text-primary);
}

.settings-head__text p {
  margin: 4px 0 0;
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}

.settings-head__actions {
  margin-left: auto;
  display: flex;
  gap: var(--radish-space-2);
  flex-shrink: 0;
}

/* ---------- 布局：左表单 + 右预览 ---------- */
.settings-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: var(--radish-space-6);
  align-items: start;
}

.settings-main {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-5);
}

.settings-form {
  display: flex;
  flex-direction: column;
  gap: var(--radish-space-5);
}

.settings-card {
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-xl);
  box-shadow: var(--radish-shadow-card);
  overflow: hidden;
}

.settings-tabs :deep(.el-tabs__header) {
  margin-bottom: var(--radish-space-4);
}

.settings-tabs :deep(.el-tabs__item) {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
}

.settings-card__body {
  padding: var(--radish-space-5) var(--radish-space-6) var(--radish-space-2);
}

.settings-card__body :deep(.el-form-item) {
  max-width: 560px;
  margin-bottom: var(--radish-space-5);
}

.field-label {
  font-size: var(--radish-font-base);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-text-primary);
}

.field-key {
  margin-left: var(--radish-space-2);
  padding: 1px 6px;
  font-family: monospace;
  font-size: var(--radish-font-xs);
  font-weight: var(--radish-weight-normal);
  color: var(--radish-text-secondary);
  background: var(--radish-fill);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-sm);
}

.field-status {
  margin-left: var(--radish-space-2);
  padding: 1px 6px;
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
  background: var(--radish-fill);
  border-radius: var(--radish-radius-sm);
}

.field-meta {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: var(--radish-space-2);
  width: 100%;
}

.field-desc {
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-base);
  color: var(--radish-text-secondary);
}

.field-actions {
  display: flex;
  align-items: center;
  gap: var(--radish-space-1);
  flex-shrink: 0;
  margin-left: auto;
}

/* ---------- 新增/编辑弹窗 ---------- */
.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 var(--radish-space-4);
}

.dialog-grid :deep(.el-form-item) {
  margin-bottom: var(--radish-space-4);
}

.dialog-field {
  width: 100%;
}

.dialog-switches {
  display: flex;
  flex-wrap: wrap;
  gap: var(--radish-space-6);
}

.dialog-group-tip {
  margin-top: 4px;
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-tight);
  color: var(--radish-warning);
}

.dialog-tip {
  margin: 0;
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-base);
  color: var(--radish-text-secondary);
}

/* ---------- 右侧：品牌实时预览 ---------- */
.settings-preview {
  position: sticky;
  top: var(--radish-space-1);
}

.preview-card {
  padding: var(--radish-space-5);
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-xl);
  box-shadow: var(--radish-shadow-card);
}

.preview-card__title {
  display: flex;
  align-items: center;
  gap: var(--radish-space-2);
  margin-bottom: var(--radish-space-4);
  font-size: var(--radish-font-sm);
  font-weight: var(--radish-weight-medium);
  color: var(--radish-text-secondary);
}

.preview-card__dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radish-radius-round);
  background: var(--radish-primary);
}

.preview-brand {
  display: flex;
  align-items: center;
  gap: var(--radish-space-3);
  padding: var(--radish-space-4);
  border-radius: var(--radish-radius-lg);
  background: var(--radish-grad-brand);
}

.preview-brand__logo {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--radish-font-lg);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-primary);
  background: var(--radish-on-brand);
  border-radius: var(--radish-radius-lg);
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.16);
}

.preview-brand__text {
  min-width: 0;
}

.preview-brand__name {
  font-size: var(--radish-font-lg);
  font-weight: var(--radish-weight-semibold);
  line-height: var(--radish-leading-tight);
  color: var(--radish-on-brand);
  word-break: break-all;
}

.preview-brand__slogan {
  margin-top: 2px;
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-tight);
  color: rgba(255, 255, 255, 0.8);
  word-break: break-all;
}

.preview-list {
  margin-top: var(--radish-space-2);
}

.preview-row {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--radish-space-3) 0;
  border-bottom: 1px solid var(--radish-border-light);
}

.preview-row:last-child {
  border-bottom: none;
}

.preview-row__label {
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

.preview-row__value {
  font-size: var(--radish-font-sm);
  line-height: var(--radish-leading-base);
  color: var(--radish-text-primary);
  word-break: break-all;
}

.preview-tip {
  margin: var(--radish-space-2) 0 0;
  padding-top: var(--radish-space-3);
  border-top: 1px dashed var(--radish-border);
  font-size: var(--radish-font-xs);
  line-height: var(--radish-leading-base);
  color: var(--radish-text-secondary);
}

/* ---------- 窄屏：预览移到表单下方 ---------- */
@media (max-width: 1100px) {
  .settings-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .settings-preview {
    position: static;
  }
}

@media (max-width: 720px) {
  .settings-page {
    padding: var(--radish-space-4);
  }

  .settings-head {
    flex-wrap: wrap;
  }

  .settings-head__actions {
    width: 100%;
    margin-left: 0;
    justify-content: flex-end;
  }

  .settings-card__body {
    padding: var(--radish-space-4) var(--radish-space-4) var(--radish-space-1);
  }

  .dialog-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
