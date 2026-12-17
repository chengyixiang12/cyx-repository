<template>
  <div class="profile-container">
    <!-- 页面标题: 主色竖条 + 说明 -->
    <div class="profile-page-head">
      <span class="profile-page-accent" />
      <h2 class="profile-page-title">个人中心</h2>
      <span class="profile-page-hint">管理你的账号信息与头像</span>
    </div>

    <div class="profile-layout">
      <!-- 左侧: 个人档案卡 -->
      <section class="profile-aside">
        <div class="profile-panel">
          <div class="profile-panel__banner">个人档案</div>
          <div class="profile-panel__body">
            <div class="avatar-wrapper">
              <el-avatar :size="88" :src="avatarUrl" class="user-avatar">
                {{ avatarFallback }}
              </el-avatar>
            </div>

            <div class="identity">
              <div class="identity__name">{{ profileForm.nickname || profileForm.username || '未设置昵称' }}</div>
              <div class="identity__account">@{{ profileForm.username || '-' }}</div>
              <div class="identity__meta">
                <el-icon>
                  <Message />
                </el-icon>
                <span>{{ profileForm.email || '未绑定邮箱' }}</span>
              </div>
            </div>

            <div class="avatar-upload">
              <el-upload class="avatar-uploader" :action="''" :upload-before="beforeAvatarUpload" :auto-upload="true"
                :show-file-list="false" :multiple="false" name="multipartFile" :http-request="uploadAvatar"
                ref="uploadRef" enctype="multipart/form-data" :limit="1">
                <el-button type="primary">
                  <el-icon>
                    <Upload />
                  </el-icon>
                  上传头像
                </el-button>
              </el-upload>

              <el-button type="danger" plain @click="removeAvatar"
                :disabled="!avatarUrl || avatarUrl.includes('default')">
                <el-icon>
                  <Delete />
                </el-icon>
                删除头像
              </el-button>
            </div>

            <p class="avatar-tip">支持 JPG、PNG 格式，大小不超过 2MB</p>
          </div>
        </div>
      </section>

      <!-- 右侧: 信息表单 -->
      <section class="profile-main">
        <div class="profile-panel profile-panel--form">
          <el-tabs v-model="activeTab" class="profile-tabs">
            <el-tab-pane label="基本信息" name="basic">
              <el-form ref="basicFormRef" :model="profileForm" :rules="basicRules" label-position="top"
                class="radish-form profile-form">
                <div class="form-grid">
                  <el-form-item label="用户名">
                    <el-input v-model="profileForm.username" disabled />
                  </el-form-item>

                  <el-form-item label="昵称" prop="nickname">
                    <el-input v-model="profileForm.nickname" placeholder="请输入昵称" />
                  </el-form-item>

                  <el-form-item label="邮箱" prop="email">
                    <el-input v-model="profileForm.email" placeholder="请输入邮箱地址" />
                  </el-form-item>

                  <el-form-item label="电话" prop="phone">
                    <el-input v-model="profileForm.phone" placeholder="请输入电话号码" />
                  </el-form-item>
                </div>

                <div class="radish-form__footer">
                  <el-button type="primary" :loading="savingBasic" :disabled="savingBasic" @click="updateProfile">保存信息</el-button>
                  <el-button :disabled="savingBasic" @click="resetBasicForm(basicFormRef)">重置</el-button>
                </div>
              </el-form>
            </el-tab-pane>

            <el-tab-pane label="修改密码" name="password">
              <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top"
                class="radish-form password-form">
                <div class="form-grid">
                  <el-form-item label="原密码" prop="oldPassword" class="form-grid__full">
                    <el-input v-model="passwordForm.oldPassword" type="password" placeholder="请输入原密码" show-password />
                  </el-form-item>

                  <el-form-item label="新密码" prop="newPassword">
                    <el-input v-model="passwordForm.newPassword" type="password" placeholder="请输入新密码" show-password />
                  </el-form-item>

                  <el-form-item label="确认密码" prop="confirmPassword">
                    <el-input v-model="passwordForm.confirmPassword" type="password" placeholder="请再次输入新密码"
                      show-password />
                  </el-form-item>
                </div>

                <div class="radish-form__footer">
                  <el-button type="primary" :loading="savingPassword" :disabled="savingPassword" @click="updatePassword">修改密码</el-button>
                  <el-button :disabled="savingPassword" @click="resetPasswordForm(passwordFormRef)">重置</el-button>
                </div>
              </el-form>
            </el-tab-pane>
          </el-tabs>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Upload, Delete, Message } from '@element-plus/icons-vue'
import type { FormInstance, FormRules, UploadProps } from 'element-plus'
import { ElMessage } from 'element-plus'
import { updatePasswordApi, getUserApi, editSelfApi } from '@/api/user'
import { GetUserVO } from '@/types/user'
import { UserInfoVO } from '@/types/login'
import { downloadFileApi, uploadFileApi } from '@/api/file'
import { getPublicKeyApi } from '@/api/auth'
import { RSAUtil } from '@/utils/rsa'
import { calculateFileMd5 } from '@/utils/filemd5'
import { showMessage } from '@/utils/message'
import { useAvatar } from '@/composables/useAvatar'

// 定义表单引用
const basicFormRef = ref<FormInstance>()
const passwordFormRef = ref<FormInstance>()

// 活动标签页
const activeTab = ref('basic')

// 提交中标记：防止重复点击保存/修改密码
const savingBasic = ref(false)
const savingPassword = ref(false)

// 用户信息表单
const profileForm = ref<GetUserVO>({
  id: '',
  username: null,
  nickname: null,
  email: null,
  phone: null,
  deptId: null,
  roleIds: null,
  avatar: null
})

const avatarUrl = ref('');
// 全局头像状态：保存资料后调用 refreshAvatar 让顶栏/首页立即同步
const { refreshAvatar } = useAvatar()

// 头像未上传/加载失败时的首字母兜底
const avatarFallback = computed(() =>
  (profileForm.value.nickname || profileForm.value.username || '?').slice(0, 1)
)

// 密码修改表单
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

// 基本信息验证规则
const basicRules = reactive<FormRules>({
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为 2-20 个字符', trigger: 'blur' }
  ]
})

// 密码验证规则
const passwordRules = reactive<FormRules>({
  oldPassword: [
    { required: true, message: '请输入原密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 个字符', trigger: 'blur' }
  ],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 个字符', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value && value === passwordForm.oldPassword) {
          callback(new Error('新密码不能与原密码相同'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== passwordForm.newPassword) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
})

// 头像上传前检查
const beforeAvatarUpload: UploadProps['beforeUpload'] = (rawFile) => {
  const isJPG = rawFile.type === 'image/jpeg' || rawFile.type === 'image/png'
  const isLt2M = rawFile.size / 1024 / 1024 < 2

  if (!isJPG) {
    ElMessage.error('头像图片只能是 JPG 或 PNG 格式!')
  }
  if (!isLt2M) {
    ElMessage.error('头像图片大小不能超过 2MB!')
  }

  return isJPG && isLt2M
}

const uploadAvatar = async (options: any) => {
  const { file } = options;
  const fileMd5 = await calculateFileMd5(file)
  const formData = new FormData()
  if (!file) showMessage('请选择头像', 'error')
  formData.append('multipartFile', file)
  formData.append('fileMd5', fileMd5)
  const res = await uploadFileApi(formData)
  profileForm.value.avatar = res.fileId
  // 上传成功后立即显示头像
  avatarUrl.value = URL.createObjectURL(file)
  // 上传接口不再返回 msg 以避免批量上传刷屏，这里单独给头像一个提示
  showMessage('头像上传成功，保存信息后生效', 'success')
}

// 删除头像：仅清空引用与预览，点击「保存信息」后才会真正写库
const removeAvatar = () => {
  avatarUrl.value = ''
  profileForm.value.avatar = null
  showMessage('头像已移除，保存信息后生效', 'success')
}

// 更新用户信息
const updateProfile = async () => {
  if (savingBasic.value) return
  savingBasic.value = true
  try {
    const valid = await basicFormRef.value?.validate().catch(() => false)
    if (!valid) return
    await editSelfApi({
      nickname: profileForm.value.nickname,
      email: profileForm.value.email,
      phone: profileForm.value.phone,
      avatar: profileForm.value.avatar
    })
    // 同步 sessionStorage（登录时写入的那份缓存），否则顶栏要重新登录才能看到新头像
    const cached = JSON.parse(sessionStorage.getItem('userInfo') || '{}')
    sessionStorage.setItem('userInfo', JSON.stringify({
      ...cached,
      nickname: profileForm.value.nickname,
      email: profileForm.value.email,
      phone: profileForm.value.phone,
      avatar: profileForm.value.avatar
    }))
    // 刷新全局头像状态，顶栏/首页立即生效
    await refreshAvatar()
    showMessage('保存成功', 'success')
  } finally {
    savingBasic.value = false
  }
}

// 修改密码
const updatePassword = async () => {
  if (savingPassword.value) return
  savingPassword.value = true
  try {
    const valid = await passwordFormRef.value?.validate().catch(() => false)
    if (!valid) return
    const publicKey = await getPublicKeyApi();
    await updatePasswordApi({
      originalPass: RSAUtil.encrypt(passwordForm.oldPassword, publicKey),
      targetPass: RSAUtil.encrypt(passwordForm.newPassword, publicKey)
    })
  } finally {
    savingPassword.value = false
  }
}

// 重置基本信息表单
const resetBasicForm = (formEl: FormInstance | undefined) => {
  if (!formEl) return
  getUserInfo()
}

// 重置密码表单
const resetPasswordForm = (formEl: FormInstance | undefined) => {
  if (!formEl) return
  formEl.resetFields()
}

// 获取用户信息：头像加载独立处理，避免头像文件丢失时整页初始化被判为失败
const getUserInfo = async () => {
  const userInfo: UserInfoVO = JSON.parse(sessionStorage.getItem('userInfo') || '{}')
  try {
    const res = await getUserApi(userInfo.id)
    profileForm.value = res
  } catch {
    ElMessage.error('获取用户信息失败')
    return
  }
  await loadAvatar(profileForm.value.avatar)
}

// 加载头像：文件可能已被删除（服务端会返回错误），此处静默降级为默认头像
const loadAvatar = async (fileId?: string | null) => {
  avatarUrl.value = ''
  if (!fileId) return
  try {
    const blob = await downloadFileApi(fileId, true)
    avatarUrl.value = URL.createObjectURL(blob)
  } catch (error) {
    console.warn('头像加载失败，文件可能已被删除:', error)
    // 清掉失效的头像引用，避免保存资料时把悬空的文件 id 再写回数据库
    profileForm.value.avatar = null
  }
}

// 页面加载时获取用户信息
onMounted(() => {
  getUserInfo()
})
</script>

<style scoped>
/* 内容区底色由 MainLayout 统一提供, 这里只负责内边距 */
.profile-container {
  padding: var(--radish-space-6);
}

/* 页面标题: 主色竖条 + 辅助说明 */
.profile-page-head {
  display: flex;
  align-items: center;
  gap: var(--radish-space-3);
  margin-bottom: var(--radish-space-5);
}

.profile-page-accent {
  width: 4px;
  height: var(--radish-font-lg);
  border-radius: var(--radish-radius-round);
  background: var(--radish-primary);
  flex-shrink: 0;
}

.profile-page-title {
  margin: 0;
  font-size: var(--radish-font-xl);
  font-weight: var(--radish-weight-semibold);
  line-height: 1;
  color: var(--radish-text-primary);
}

.profile-page-hint {
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}

/* 左档案卡固定宽度, 右表单自适应 */
.profile-layout {
  display: grid;
  grid-template-columns: minmax(260px, 300px) minmax(0, 1fr);
  gap: var(--radish-space-6);
  align-items: start;
}

.profile-panel {
  background: var(--radish-bg-card);
  border: 1px solid var(--radish-border-light);
  border-radius: var(--radish-radius-lg);
  box-shadow: var(--radish-shadow-card);
  overflow: hidden;
}

.profile-panel--form {
  padding: var(--radish-space-4) var(--radish-space-6) var(--radish-space-6);
}

/* 档案卡顶条: 复用首页欢迎卡的品牌渐变令牌 */
.profile-panel__banner {
  padding: var(--radish-space-4) var(--radish-space-5);
  background: var(--radish-grad-brand);
  color: var(--radish-bg-card);
  font-size: var(--radish-font-md);
  font-weight: var(--radish-weight-semibold);
}

.profile-panel__body {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: var(--radish-space-3);
  padding: var(--radish-space-6) var(--radish-space-5);
}

.avatar-wrapper {
  display: flex;
  justify-content: center;
}

/* 头像: 白色内圈 + 主色光环 */
.user-avatar {
  border: 3px solid var(--radish-bg-card);
  box-shadow: 0 0 0 2px var(--radish-primary-light-7), var(--radish-shadow-card);
  background: var(--radish-primary-light-9);
  color: var(--radish-primary);
  font-size: var(--radish-font-2xl);
  font-weight: var(--radish-weight-semibold);
}

.identity {
  width: 100%;
  text-align: center;
}

.identity__name {
  font-size: var(--radish-font-lg);
  font-weight: var(--radish-weight-semibold);
  color: var(--radish-text-primary);
}

.identity__account {
  margin-top: var(--radish-space-1);
  font-size: var(--radish-font-sm);
  color: var(--radish-text-secondary);
}

.identity__meta {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: var(--radish-space-1);
  max-width: 100%;
  margin-top: var(--radish-space-3);
  padding: var(--radish-space-1) var(--radish-space-3);
  border-radius: var(--radish-radius-round);
  background: var(--radish-fill);
  color: var(--radish-text-regular);
  font-size: var(--radish-font-xs);
}

.identity__meta span {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.avatar-upload {
  display: flex;
  justify-content: center;
  flex-wrap: wrap;
  gap: var(--radish-space-2);
  margin-top: var(--radish-space-2);
}

.avatar-upload :deep(.el-icon) {
  font-size: var(--radish-font-base);
}

.avatar-tip {
  margin: 0;
  text-align: center;
  font-size: var(--radish-font-xs);
  color: var(--radish-text-secondary);
}

/* 两列栅格: 短字段并排, 长字段占满一行 */
.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: var(--radish-space-6);
}

.form-grid__full {
  grid-column: 1 / -1;
}

.profile-tabs :deep(.el-tabs__item) {
  font-size: var(--radish-font-md);
}

.profile-tabs :deep(.el-tabs__content) {
  padding: var(--radish-space-6) 0 0;
}

/* 窄屏: 左右堆叠, 表单改单列 */
@media (max-width: 900px) {
  .profile-layout {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
