<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 class="title">{{ isLogin ? '用户登录' : '用户注册' }}</h2>

      <!-- 登录表单 -->
      <el-form v-if="isLogin" :model="loginForm" :rules="loginRules" ref="loginFormRef">
        <el-form-item prop="username">
          <el-input
            v-model="loginForm.username"
            placeholder="用户名/手机号"
            prefix-icon="User"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="密码"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-button type="primary" class="submit-btn" @click="handleLogin" :loading="loading">登录</el-button>

        <div class="login-footer">
          <span class="forgot-link" @click="openForgotDialog">忘记密码？</span>
        </div>
      </el-form>

      <!-- 注册表单 -->
      <el-form v-else :model="registerForm" :rules="registerRules" ref="registerFormRef">
        <el-form-item prop="username">
          <el-input
            v-model="registerForm.username"
            placeholder="用户名"
            prefix-icon="User"
          />
        </el-form-item>
        <el-form-item prop="password">
          <el-input
            v-model="registerForm.password"
            type="password"
            placeholder="密码（不少于6位）"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item prop="confirmPassword">
          <el-input
            v-model="registerForm.confirmPassword"
            type="password"
            placeholder="请再次输入密码"
            prefix-icon="Lock"
            show-password
          />
        </el-form-item>
        <el-form-item prop="captchaCode">
          <div class="code-input-wrapper">
            <el-input
              v-model="registerForm.captchaCode"
              placeholder="验证码"
              prefix-icon="Key"
              maxlength="4"
            />
            <img
              v-if="registerCaptchaImage"
              :src="registerCaptchaImage"
              class="captcha-img"
              @click="refreshRegisterCaptcha"
              title="点击刷新"
              alt="验证码"
            />
            <div v-else class="captcha-placeholder" @click="refreshRegisterCaptcha">点击获取</div>
          </div>
        </el-form-item>
        <el-button type="primary" class="submit-btn" @click="handleRegister" :loading="loading">注册</el-button>
      </el-form>

      <div class="switch-mode">
        <span @click="switchMode">
          {{ isLogin ? '还没有账号？去注册' : '已有账号？去登录' }}
        </span>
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
import { login, register, getCaptcha, resetPassword } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const isLogin = ref(true)
const loading = ref(false)

// 登录表单
const loginFormRef = ref()
const loginForm = reactive({ username: '', password: '' })
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 注册表单
const registerFormRef = ref()
const registerForm = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  captchaKey: '',
  captchaCode: ''
})
// 注册验证码图片
const registerCaptchaImage = ref('')

// 密码确认校验
const registerConfirmValidator = (_rule: any, value: string, callback: any) => {
  if (value !== registerForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码不能少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: registerConfirmValidator, trigger: 'blur' }
  ],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

// 获取注册验证码
const refreshRegisterCaptcha = async () => {
  try {
    const res = await getCaptcha()
    registerForm.captchaKey = res.data.key
    registerCaptchaImage.value = res.data.image
  } catch (error) {
    console.error(error)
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

// 获取忘记密码验证码
const refreshForgotCaptcha = async () => {
  try {
    const res = await getCaptcha()
    forgotForm.captchaKey = res.data.key
    forgotCaptchaImage.value = res.data.image
  } catch (error) {
    console.error(error)
  }
}

// 切换登录/注册模式
const switchMode = () => {
  isLogin.value = !isLogin.value
  // 切换到注册时自动获取验证码
  if (!isLogin.value) {
    refreshRegisterCaptcha()
  }
  // 清空表单
  if (isLogin.value) {
    registerFormRef.value?.resetFields()
    registerCaptchaImage.value = ''
  } else {
    loginFormRef.value?.resetFields()
  }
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
    // 构建模式校验：商家端只允许商家登录，运营端只允许管理员登录
    const appType = import.meta.env.VITE_APP_TYPE
    const userType = res.data.userType
    if (appType === 'merchant' && userType !== 1) {
      ElMessage.error('您输入的账号并非商家账号，请重新输入')
      loading.value = false
      return
    }
    if (appType === 'admin' && userType !== 2) {
      ElMessage.error('您输入的账号并非管理员账号，请重新输入')
      loading.value = false
      return
    }
    userStore.setToken(res.data.token)
    // LoginVO 本身就是 userInfo，直接传入
    userStore.setUserInfo(res.data)
    ElMessage.success('登录成功')
    // 根据角色跳转：商家→商家后台，管理员→运营后台，普通用户→首页
    const redirect = route.query.redirect as string
    if (redirect) {
      router.push(redirect)
    } else if (userType === 1) {
      router.push('/merchant/dashboard')
    } else if (userType === 2) {
      router.push('/admin/dashboard')
    } else {
      router.push('/')
    }
  } catch (error: any) {
    console.error('登录失败:', error)
    ElMessage.error(error?.message || '登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}

// 注册
const handleRegister = async () => {
  try {
    await registerFormRef.value?.validate()
  } catch {
    return
  }

  loading.value = true
  try {
    await register({
      username: registerForm.username,
      password: registerForm.password,
      confirmPassword: registerForm.confirmPassword,
      captchaKey: registerForm.captchaKey,
      captchaCode: registerForm.captchaCode
    })
    ElMessage.success('注册成功，请登录')
    isLogin.value = true
    loginForm.username = registerForm.username
  } catch (error: any) {
    console.error(error)
    ElMessage.error(error?.message || '注册失败，请稍后重试')
    // 注册失败刷新验证码
    refreshRegisterCaptcha()
  } finally {
    loading.value = false
  }
}

// 重置密码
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
    isLogin.value = true
    loginForm.username = forgotForm.username
  } catch (error) {
    console.error(error)
    // 失败刷新验证码
    refreshForgotCaptcha()
  } finally {
    resetting.value = false
  }
}

// 打开忘记密码对话框时获取验证码
const openForgotDialog = () => {
  showForgotDialog.value = true
  refreshForgotCaptcha()
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.login-card {
  width: 400px;
  padding: 20px;
}

.title {
  text-align: center;
  margin-bottom: 30px;
  color: #333;
}

.submit-btn {
  width: 100%;
  margin-top: 10px;
}

.switch-mode {
  text-align: center;
  margin-top: 20px;
  cursor: pointer;
  color: #409eff;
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

.code-btn {
  white-space: nowrap;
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
</style>
