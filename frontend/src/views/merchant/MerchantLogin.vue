<template>
  <div class="merchant-login-container">
    <el-card class="login-card">
      <div class="login-header">
        <h2 class="title">商家登陆</h2>
        <p class="subtitle">欢迎来到商家管理后台</p>
      </div>

      <el-form :model="loginForm" :rules="loginRules" ref="loginFormRef">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="用户名/手机号"
            prefix-icon="User"
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="密码"
            prefix-icon="Lock"
            show-password
            @keyup.enter="handleLogin"
          />
        </el-form-item>
        <el-button type="primary" class="submit-btn" @click="handleLogin" :loading="loading">登录</el-button>
      </el-form>

      <div class="login-footer">
        <span class="forgot-link" @click="openForgotDialog">忘记密码？</span>
      </div>

      <div class="register-enter">
        <el-divider />
        <span class="register-label">想成为商家？</span>
        <el-link type="warning" @click="$router.push('/merchant/register')">申请入驻</el-link>
        <div class="register-hint">注册账号并提交资质，审核通过即可成为商家</div>
      </div>
    </el-card>

    <!-- 忘记密码对话框 -->
    <el-dialog v-model="showForgotDialog" title="重置密码" width="400px">
      <el-form :model="forgotForm" :rules="forgotRules" ref="forgotFormRef">
        <el-form-item prop="username">
          <el-input
            v-model="forgotForm.username"
            placeholder="请输入用户名"
            prefix-icon="User"
          />
        </el-form-item>
        <el-form-item prop="captchaCode">
          <div class="code-input-wrapper">
            <el-input
              v-model="forgotForm.captchaCode"
              placeholder="验证码"
              prefix-icon="Key"
              maxlength="4"
            />
            <img
              v-if="forgotCaptchaImage"
              :src="forgotCaptchaImage"
              class="captcha-img"
              @click="refreshForgotCaptcha"
              title="点击刷新"
              alt="验证码"
            />
            <div v-else class="captcha-placeholder" @click="refreshForgotCaptcha">点击获取</div>
          </div>
        </el-form-item>
        <el-form-item prop="newPassword">
          <el-input
            v-model="forgotForm.newPassword"
            type="password"
            placeholder="新密码（不少于6位）"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input
            v-model="forgotForm.confirmPassword"
            type="password"
            placeholder="确认新密码"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showForgotDialog = false">取消</el-button>
        <el-button type="primary" @click="handleResetPassword" :loading="resetting">重置密码</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { login, getCaptcha, resetPassword } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const loading = ref(false)

// 登录表单
const loginFormRef = ref()
const loginForm = reactive({ username: '', password: '' })
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 登录
const handleLogin = async () => {
  try {
    await loginFormRef.value?.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    const res = await login(loginForm)
    const userType = res.data.userType
    // 商家端只允许商家登录
    if (userType !== 1) {
      ElMessage.error('您输入的账号并非商家账号，请重新输入')
      loading.value = false
      return
    }
    userStore.setToken(res.data.token)
    userStore.setUserInfo(res.data)
    ElMessage.success('登录成功')
    const redirect = route.query.redirect as string
    router.push(redirect || '/merchant/dashboard')
  } catch (error: any) {
    console.error('登录失败:', error)
    ElMessage.error(error?.message || '登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}

// 忘记密码
const showForgotDialog = ref(false)
const forgotFormRef = ref()
const forgotForm = reactive({
  username: '',
  captchaKey: '',
  captchaCode: '',
  newPassword: '',
  confirmPassword: ''
})
const forgotCaptchaImage = ref('')
const resetting = ref(false)

const forgotConfirmValidator = (_rule: any, value: string, callback: any) => {
  if (value !== forgotForm.newPassword) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const forgotRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    { validator: forgotConfirmValidator, trigger: 'blur' }
  ]
}

const refreshForgotCaptcha = async () => {
  try {
    const res = await getCaptcha()
    forgotForm.captchaKey = res.data.key
    forgotCaptchaImage.value = res.data.image
  } catch (error) {
    console.error(error)
  }
}

const handleResetPassword = async () => {
  try {
    await forgotFormRef.value?.validate()
  } catch {
    return
  }

  resetting.value = true
  try {
    await resetPassword({
      username: forgotForm.username,
      captchaKey: forgotForm.captchaKey,
      captchaCode: forgotForm.captchaCode,
      newPassword: forgotForm.newPassword,
      confirmPassword: forgotForm.confirmPassword
    })
    ElMessage.success('密码重置成功，请登录')
    showForgotDialog.value = false
    forgotFormRef.value?.resetFields()
    forgotCaptchaImage.value = ''
    loginForm.username = forgotForm.username
  } catch (error) {
    console.error(error)
    refreshForgotCaptcha()
  } finally {
    resetting.value = false
  }
}

const openForgotDialog = () => {
  showForgotDialog.value = true
  refreshForgotCaptcha()
}
</script>

<style scoped>
.merchant-login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #f59e0b 0%, #d97706 100%);
}

.login-card {
  width: 400px;
  padding: 20px;
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.title {
  margin-bottom: 8px;
  color: #333;
}

.subtitle {
  color: #909399;
  font-size: 14px;
}

.submit-btn {
  width: 100%;
  margin-top: 10px;
}

.login-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 10px;
}

.forgot-link {
  color: #409eff;
  cursor: pointer;
  font-size: 14px;
}

.forgot-link:hover {
  text-decoration: underline;
}

.code-input-wrapper {
  display: flex;
  gap: 10px;
  width: 100%;
}

.code-input-wrapper .el-input {
  flex: 1;
}

.captcha-img {
  height: 40px;
  width: 120px;
  cursor: pointer;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
}

.captcha-placeholder {
  height: 40px;
  width: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #f5f7fa;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  color: #909399;
  font-size: 12px;
  cursor: pointer;
}

.captcha-placeholder:hover {
  color: #409eff;
  border-color: #409eff;
}

.register-enter {
  text-align: center;
  margin-top: 8px;
}
.register-label {
  font-size: 14px;
  color: #909399;
}
.register-hint {
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 4px;
}
</style>
