<template>
  <div class="settings-container">
    <h3>账号设置</h3>

    <el-tabs v-model="activeTab">
      <!-- 基本信息 -->
      <el-tab-pane label="基本信息" name="basic">
        <el-form :model="basicForm" :rules="basicRules" ref="basicFormRef" label-width="100px">
          <el-form-item label="头像">
            <div class="avatar-upload">
              <el-avatar :size="80" :src="basicForm.avatar || ''" />
              <el-upload
                class="avatar-uploader"
                action="#"
                :show-file-list="false"
                :before-upload="beforeAvatarUpload"
              >
                <el-button type="primary" link>更换头像</el-button>
              </el-upload>
            </div>
          </el-form-item>
          <el-form-item label="昵称" prop="nickname">
            <el-input v-model="basicForm.nickname" placeholder="请输入昵称" maxlength="20" />
          </el-form-item>
          <el-form-item label="性别">
            <el-radio-group v-model="basicForm.gender">
              <el-radio :value="0">保密</el-radio>
              <el-radio :value="1">男</el-radio>
              <el-radio :value="2">女</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="basicForm.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="saveBasicInfo" :loading="savingBasic">保存修改</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>

      <!-- 修改手机号 -->
      <el-tab-pane label="修改手机号" name="phone">
        <el-form :model="phoneForm" :rules="phoneRules" ref="phoneFormRef" label-width="100px">
          <el-form-item label="当前手机号">
            <span>{{ maskedPhone }}</span>
          </el-form-item>
          <el-form-item label="新手机号" prop="newPhone">
            <el-input v-model="phoneForm.newPhone" placeholder="请输入新手机号" maxlength="11" />
          </el-form-item>
          <el-form-item label="验证码" prop="code">
            <div class="code-input">
              <el-input v-model="phoneForm.code" placeholder="请输入验证码" maxlength="6" />
              <el-button
                type="primary"
                :disabled="phoneCountdown > 0"
                :loading="sendingPhoneCode"
                @click="sendPhoneCode"
              >
                {{ phoneCountdown > 0 ? `${phoneCountdown}s后重发` : '获取验证码' }}
              </el-button>
            </div>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="changePhone" :loading="changingPhone">确认更换</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>

      <!-- 修改密码 -->
      <el-tab-pane label="修改密码" name="password">
        <el-form :model="passwordForm" :rules="passwordRules" ref="passwordFormRef" label-width="100px">
          <el-form-item label="原密码" prop="oldPassword">
            <el-input
              v-model="passwordForm.oldPassword"
              type="password"
              placeholder="请输入原密码"
              show-password
            />
          </el-form-item>
          <el-form-item label="新密码" prop="newPassword">
            <el-input
              v-model="passwordForm.newPassword"
              type="password"
              placeholder="请输入新密码（不少于6位）"
              show-password
            />
          </el-form-item>
          <el-form-item label="确认密码" prop="confirmPassword">
            <el-input
              v-model="passwordForm.confirmPassword"
              type="password"
              placeholder="请再次输入新密码"
              show-password
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="changePassword" :loading="changingPassword">确认修改</el-button>
          </el-form-item>
        </el-form>
      </el-tab-pane>

      <!-- 账号安全 -->
      <el-tab-pane label="账号安全" name="security">
        <div class="security-info">
          <el-descriptions :column="1" border>
            <el-descriptions-item label="账号ID">{{ userStore.userInfo?.userId ?? userStore.userInfo?.id }}</el-descriptions-item>
            <el-descriptions-item label="用户名">{{ userStore.userInfo?.username }}</el-descriptions-item>
            <el-descriptions-item label="注册时间">{{ userStore.userInfo?.createTime || '-' }}</el-descriptions-item>
            <el-descriptions-item label="上次登录">{{ userStore.userInfo?.lastLoginTime || '-' }}</el-descriptions-item>
          </el-descriptions>

          <div class="danger-zone">
            <h4>危险操作</h4>
            <el-button type="danger" @click="showLogoutAll = true">退出所有设备</el-button>
            <el-button type="danger" plain @click="showDeleteAccount = true">注销账号</el-button>
          </div>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 退出所有设备确认 -->
    <el-dialog v-model="showLogoutAll" title="退出所有设备" width="400px">
      <p>确定要退出所有登录设备吗？退出后需要重新登录。</p>
      <template #footer>
        <el-button @click="showLogoutAll = false">取消</el-button>
        <el-button type="danger" @click="logoutAll" :loading="loggingOut">确认退出</el-button>
      </template>
    </el-dialog>

    <!-- 注销账号确认 -->
    <el-dialog v-model="showDeleteAccount" title="注销账号" width="400px">
      <el-alert type="warning" :closable="false" show-icon>
        <template #title>注销后数据将无法恢复</template>
        注销账号后，您的所有数据将被永久删除，且无法恢复。
      </el-alert>
      <p style="margin-top: 15px;">请输入"确认注销"以继续：</p>
      <el-input v-model="deleteConfirmText" placeholder='请输入"确认注销"' />
      <template #footer>
        <el-button @click="showDeleteAccount = false">取消</el-button>
        <el-button
          type="danger"
          :disabled="deleteConfirmText !== '确认注销'"
          @click="deleteAccount"
          :loading="deletingAccount"
        >
          确认注销
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { sendSmsCode } from '@/api/auth'
import { updateUserInfo, updatePhone, updatePassword } from '@/api/user'
import { uploadAvatar } from '@/api/file'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('basic')
const savingBasic = ref(false)
const changingPhone = ref(false)
const changingPassword = ref(false)
const loggingOut = ref(false)
const deletingAccount = ref(false)
const sendingPhoneCode = ref(false)
const phoneCountdown = ref(0)
const showLogoutAll = ref(false)
const showDeleteAccount = ref(false)
const deleteConfirmText = ref('')

// 基本信息表单
const basicFormRef = ref()
const basicForm = reactive({
  avatar: userStore.userInfo?.avatar || '',
  nickname: userStore.userInfo?.nickname || '',
  gender: userStore.userInfo?.gender || 0,
  email: userStore.userInfo?.email || ''
})

const basicRules = {
  nickname: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 20, message: '昵称长度为2-20个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '请输入正确的邮箱地址', trigger: 'blur' }
  ]
}

// 手机号脱敏显示
const maskedPhone = computed(() => {
  const phone = userStore.userInfo?.phone || ''
  if (phone.length === 11) {
    return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2')
  }
  return phone || '未绑定'
})

// 修改手机号表单
const phoneFormRef = ref()
const phoneForm = reactive({
  newPhone: '',
  code: ''
})

const phoneValidator = (_rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请输入手机号'))
  } else if (!/^1[3-9]\d{9}$/.test(value)) {
    callback(new Error('请输入正确的手机号'))
  } else {
    callback()
  }
}

const phoneRules = {
  newPhone: [{ required: true, validator: phoneValidator, trigger: 'blur' }],
  code: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

// 修改密码表单
const passwordFormRef = ref()
const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const passwordConfirmValidator = (_rule: any, value: string, callback: any) => {
  if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: passwordConfirmValidator, trigger: 'blur' }
  ]
}

// 头像上传
const beforeAvatarUpload = async (file: File) => {
  const isImage = file.type === 'image/jpeg' || file.type === 'image/png'
  const isLt500K = file.size / 1024 < 500

  if (!isImage) {
    ElMessage.error('只能上传 JPG/PNG 格式的图片')
    return false
  }
  if (!isLt500K) {
    ElMessage.error('头像大小不能超过 500KB')
    return false
  }

  try {
    const res = await uploadAvatar(file)
    basicForm.avatar = res.data?.url || ''
    ElMessage.success('头像上传成功')
  } catch (error) {
    console.error(error)
    ElMessage.error('头像上传失败')
  }
  return false
}

// 保存基本信息
const saveBasicInfo = async () => {
  try {
    await basicFormRef.value?.validate()
  } catch {
    return
  }

  savingBasic.value = true
  try {
    await updateUserInfo({
      nickname: basicForm.nickname,
      gender: basicForm.gender,
      email: basicForm.email,
      avatar: basicForm.avatar
    })
    userStore.setUserInfo({
      ...userStore.userInfo,
      nickname: basicForm.nickname,
      gender: basicForm.gender,
      email: basicForm.email,
      avatar: basicForm.avatar
    })
    ElMessage.success('保存成功')
  } catch (error: any) {
    console.error(error)
    ElMessage.error(error?.message || '保存失败')
  } finally {
    savingBasic.value = false
  }
}

// 发送验证码
const sendPhoneCode = async () => {
  try {
    await phoneFormRef.value?.validateField('newPhone')
  } catch {
    return
  }

  sendingPhoneCode.value = true
  try {
    await sendSmsCode(phoneForm.newPhone)
    ElMessage.success('验证码已发送')
    phoneCountdown.value = 60
    const timer = setInterval(() => {
      phoneCountdown.value--
      if (phoneCountdown.value <= 0) {
        clearInterval(timer)
      }
    }, 1000)
  } catch (error) {
    console.error(error)
  } finally {
    sendingPhoneCode.value = false
  }
}

// 更换手机号
const changePhone = async () => {
  try {
    await phoneFormRef.value?.validate()
  } catch {
    return
  }

  changingPhone.value = true
  try {
    await updatePhone(phoneForm.newPhone, phoneForm.code)
    ElMessage.success('手机号更换成功')
    userStore.setUserInfo({
      ...userStore.userInfo,
      phone: phoneForm.newPhone
    })
    phoneForm.newPhone = ''
    phoneForm.code = ''
  } catch (error: any) {
    console.error(error)
    ElMessage.error(error?.message || '手机号更换失败')
  } finally {
    changingPhone.value = false
  }
}

// 修改密码
const changePassword = async () => {
  try {
    await passwordFormRef.value?.validate()
  } catch {
    return
  }

  changingPassword.value = true
  try {
    await updatePassword(passwordForm.oldPassword, passwordForm.newPassword)
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    router.push('/login')
  } catch (error: any) {
    console.error(error)
    ElMessage.error(error?.message || '密码修改失败')
  } finally {
    changingPassword.value = false
  }
}

// 退出所有设备
const logoutAll = async () => {
  loggingOut.value = true
  try {
    // TODO: 调用后端接口
    await new Promise(resolve => setTimeout(resolve, 500))
    ElMessage.success('已退出所有设备')
    showLogoutAll.value = false
    userStore.logout()
    router.push('/login')
  } catch (error) {
    console.error(error)
  } finally {
    loggingOut.value = false
  }
}

// 注销账号
const deleteAccount = async () => {
  deletingAccount.value = true
  try {
    // TODO: 调用后端接口
    await new Promise(resolve => setTimeout(resolve, 500))
    ElMessage.success('账号已注销')
    showDeleteAccount.value = false
    userStore.logout()
    router.push('/')
  } catch (error) {
    console.error(error)
  } finally {
    deletingAccount.value = false
  }
}
</script>

<style scoped>
.settings-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.settings-container h3 {
  margin-bottom: 20px;
}

.avatar-upload {
  display: flex;
  align-items: center;
  gap: 20px;
}

.code-input {
  display: flex;
  gap: 10px;
}

.code-input .el-input {
  flex: 1;
}

.security-info {
  max-width: 500px;
}

.danger-zone {
  margin-top: 30px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.danger-zone h4 {
  color: #f56c6c;
  margin-bottom: 15px;
}

.danger-zone .el-button {
  margin-right: 10px;
}
</style>
