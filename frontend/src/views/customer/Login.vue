<template>
  <div class="login-container">
    <!-- 左侧品牌区（小屏隐藏） -->
    <div class="brand-panel">
      <div class="brand-decoration brand-circle-1"></div>
      <div class="brand-decoration brand-circle-2"></div>
      <div class="brand-inner">
        <h1 class="brand-logo">Maket 电商</h1>
        <p class="brand-slogan">好物，触手可及</p>
        <ul class="brand-trust">
          <li>
            <el-icon><CircleCheck /></el-icon>
            <span>正品保障 · 品牌直供</span>
          </li>
          <li>
            <el-icon><CircleCheck /></el-icon>
            <span>极速物流 · 次日送达</span>
          </li>
          <li>
            <el-icon><CircleCheck /></el-icon>
            <span>7天无理由 · 安心退换</span>
          </li>
        </ul>
        <!-- 玻璃拟态数据卡：视觉锚点 -->
        <div class="brand-stat">
          <div class="stat-item">
            <span class="stat-num">100万+</span>
            <span class="stat-label">用户的信赖之选</span>
          </div>
          <div class="stat-divider"></div>
          <div class="stat-item">
            <span class="stat-num">20000+</span>
            <span class="stat-label">正品好物任你挑</span>
          </div>
        </div>
        <p class="brand-copyright">© 2026 Maket · 让每一次购物都值得期待</p>
      </div>
    </div>

    <!-- 右侧表单区 -->
    <div class="form-panel">
      <!-- 右侧呼应装饰：与左侧同一视觉语言 -->
      <div class="form-echo echo-1"></div>
      <div class="form-echo echo-2"></div>
      <div class="form-echo echo-3"></div>
      <div class="form-wrapper">
        <div class="form-header">
          <h2 class="title">{{ isLogin ? '欢迎回来' : '创建账号' }}</h2>
          <p class="subtitle">{{ isLogin ? '登录后继续购物' : '注册后开启购物之旅' }}</p>
        </div>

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
        <div class="form-extra">
          <el-checkbox v-model="rememberName">记住用户名</el-checkbox>
        </div>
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
        <div class="form-extra">
          <el-checkbox v-model="agreeTerms">
            我已阅读并同意
            <span class="agreement-link">《Maket 服务协议》</span>
            与
            <span class="agreement-link">《隐私政策》</span>
          </el-checkbox>
        </div>
        <el-button type="primary" class="submit-btn" @click="handleRegister" :loading="loading">注册</el-button>
      </el-form>

      <div class="switch-mode">
        <span @click="switchMode">
          {{ isLogin ? '还没有账号？去注册' : '已有账号？去登录' }}
        </span>
      </div>
      </div>
    </div>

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
import { CircleCheck } from '@element-plus/icons-vue'
import { login, register, getCaptcha, resetPassword } from '@/api/auth'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const isLogin = ref(true)
const loading = ref(false)

// 记住用户名 / 服务协议勾选
const rememberName = ref(false)
const agreeTerms = ref(false)

// 登录表单
const loginFormRef = ref()
const loginForm = reactive({ username: '', password: '' })

// 回填记住的用户名
const savedUsername = localStorage.getItem('rememberUsername')
if (savedUsername) {
  loginForm.username = savedUsername
  rememberName.value = true
}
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
    // 记住/清除用户名
    if (rememberName.value) {
      localStorage.setItem('rememberUsername', loginForm.username)
    } else {
      localStorage.removeItem('rememberUsername')
    }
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
  if (!agreeTerms.value) {
    ElMessage.warning('请先阅读并同意服务协议与隐私政策')
    return
  }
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
  position: relative;
  display: flex;
  min-height: 100vh;
  /* 整页一张蓝色渐变画布，左右两半天然一体 */
  background: linear-gradient(160deg, var(--mk-primary) 0%, var(--mk-primary-deep) 100%);
  overflow: hidden;
}

/* ===== 左侧品牌区 ===== */
.brand-panel {
  flex: 0 0 42%;
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  /* 背景透明，直接透出整页蓝色渐变，视觉与右半区无缝 */
  background: transparent;
  overflow: hidden;
}

.brand-decoration {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

.brand-circle-1 {
  width: 420px;
  height: 420px;
  border: 1px solid rgba(255, 255, 255, 0.12);
  top: -120px;
  right: -100px;
}

.brand-circle-2 {
  width: 300px;
  height: 300px;
  background: rgba(255, 255, 255, 0.06);
  bottom: -80px;
  left: -60px;
}

.brand-inner {
  position: relative;
  z-index: 1;
  padding: 40px;
  color: #fff;
  max-width: 420px;
}

.brand-logo {
  font-size: 36px;
  font-weight: 700;
  margin: 0 0 12px;
  letter-spacing: 1px;
}

.brand-slogan {
  font-size: 17px;
  opacity: 0.85;
  margin: 0 0 48px;
}

.brand-trust {
  list-style: none;
  margin: 0 0 36px;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.brand-trust li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  opacity: 0.92;
}

.brand-trust .el-icon {
  font-size: 18px;
  color: #bfdbfe;
  flex-shrink: 0;
}

/* 玻璃拟态数据卡：视觉锚点 */
.brand-stat {
  display: flex;
  align-items: center;
  gap: 24px;
  padding: 20px 28px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.12);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(255, 255, 255, 0.18);
  width: fit-content;
}

.stat-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-num {
  font-size: 26px;
  font-weight: 700;
  line-height: 1;
}

.stat-label {
  font-size: 12px;
  opacity: 0.75;
}

.stat-divider {
  width: 1px;
  height: 36px;
  background: rgba(255, 255, 255, 0.25);
}

/* 版权：文档流内自然排布，绝不遮挡 */
.brand-copyright {
  margin: 56px 0 0;
  font-size: 12px;
  opacity: 0.55;
}

/* ===== 右侧表单区：同一张蓝色画布的延续，白卡浮起 ===== */
.form-panel {
  position: relative;
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background: transparent;
}

/* 右侧装饰：与左侧圆环同一视觉语言（半透明白），整页一体 */
.form-echo {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
}

/* 右上描边大圆环，对应左侧右上圆环 */
.echo-1 {
  width: 500px;
  height: 500px;
  border: 1.5px solid rgba(255, 255, 255, 0.14);
  top: -180px;
  right: -130px;
}

/* 右下实心光斑，对应左侧左下圆斑 */
.echo-2 {
  width: 340px;
  height: 340px;
  background: rgba(255, 255, 255, 0.06);
  bottom: -130px;
  right: 10%;
}

/* 中部小圆点缀 */
.echo-3 {
  width: 150px;
  height: 150px;
  background: rgba(255, 255, 255, 0.07);
  top: 16%;
  left: 5%;
}

.form-wrapper {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 420px;
  background: var(--mk-surface);
  border-radius: 16px;
  padding: 40px 36px;
  box-shadow: 0 20px 50px rgba(30, 58, 138, 0.30);
}

.form-header {
  margin-bottom: 32px;
}

.title {
  margin: 0 0 8px;
  color: var(--mk-text);
  font-size: 26px;
  font-weight: 700;
}

.subtitle {
  margin: 0;
  color: var(--mk-text-secondary);
  font-size: 14px;
}

.form-wrapper :deep(.el-input__wrapper) {
  padding: 4px 14px;
  border-radius: var(--mk-radius-sm);
}

.form-wrapper :deep(.el-input__inner) {
  height: 38px;
}

.submit-btn {
  width: 100%;
  margin-top: 12px;
  height: 46px;
  font-size: 16px;
  border-radius: var(--mk-radius-sm);
}

.switch-mode {
  text-align: center;
  margin-top: 24px;
  cursor: pointer;
  color: var(--mk-primary);
  font-size: 14px;
  transition: color 0.2s;
}

.switch-mode:hover {
  color: var(--mk-primary-dark);
}

/* 勾选行：记住用户名 / 服务协议 */
.form-extra {
  display: flex;
  align-items: center;
  margin: 4px 0 4px;
}

.form-extra :deep(.el-checkbox__label) {
  font-size: 13px;
  color: var(--mk-text-secondary);
}

.agreement-link {
  color: var(--mk-primary);
  cursor: pointer;
}

.agreement-link:hover {
  text-decoration: underline;
}

.login-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 4px;
}

.forgot-link {
  color: var(--mk-text-secondary);
  cursor: pointer;
  font-size: 14px;
  transition: color 0.2s;
}

.forgot-link:hover {
  color: var(--mk-primary);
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
  height: 46px;
  width: 120px;
  cursor: pointer;
  border-radius: var(--mk-radius-sm);
  border: 1px solid var(--mk-border);
}

.captcha-placeholder {
  height: 46px;
  width: 120px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--mk-primary-light);
  border: 1px dashed var(--mk-primary-lighter);
  border-radius: var(--mk-radius-sm);
  color: var(--mk-text-muted);
  font-size: 12px;
  cursor: pointer;
}

.captcha-placeholder:hover {
  color: var(--mk-primary);
  border-color: var(--mk-primary);
}

/* ===== 响应式：小屏隐藏品牌区 ===== */
@media (max-width: 768px) {
  .brand-panel {
    display: none;
  }

  .form-panel {
    padding: 24px 20px;
  }
}
</style>
