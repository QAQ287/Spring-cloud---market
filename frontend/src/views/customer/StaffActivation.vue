<template>
  <div class="activation-container">
    <el-card class="activation-card">
      <!-- Token 校验中 -->
      <template v-if="phase === 'loading'">
        <div class="loading-box">
          <el-icon :size="36" class="is-loading"><Loading /></el-icon>
          <p>验证激活链接...</p>
        </div>
      </template>

      <!-- 设置密码 -->
      <template v-if="phase === 'setPassword'">
        <h2>激活员工账号</h2>
        <p class="subtitle">手机号：{{ phone }}</p>
        <el-divider />
        <el-form :model="form" :rules="rules" ref="formRef" label-width="0">
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="设置登录密码（不少于6位）"
              prefix-icon="Lock"
              show-password
              size="large"
            />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="确认密码"
              prefix-icon="Lock"
              show-password
              size="large"
            />
          </el-form-item>
          <el-button
            type="primary"
            size="large"
            class="submit-btn"
            @click="handleActivate"
            :loading="loading"
          >
            激活账号
          </el-button>
        </el-form>
        <p class="hint">首次登录后即可使用手机号 + 密码登录运营后台</p>
      </template>

      <!-- 激活成功 -->
      <template v-if="phase === 'success'">
        <div class="result-box">
          <el-icon :size="64" color="#67c23a"><SuccessFilled /></el-icon>
          <h2>账号激活成功</h2>
          <p>您现在可以使用手机号登录运营后台</p>
          <el-button type="primary" size="large" @click="$router.push('/login')" style="margin-top: 20px;">
            前往登录
          </el-button>
        </div>
      </template>

      <!-- 激活失败 -->
      <template v-if="phase === 'error'">
        <div class="result-box">
          <el-icon :size="64" color="#f56c6c"><CircleCloseFilled /></el-icon>
          <h2>激活失败</h2>
          <p>{{ errorMsg }}</p>
          <el-button @click="$router.push('/login')" style="margin-top: 16px;">返回登录</el-button>
        </div>
      </template>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { activateStaff } from '@/api/admin/staff'

const route = useRoute()
const phone = ref('')
const token = ref('')
const phase = ref<'loading' | 'setPassword' | 'success' | 'error'>('loading')
const errorMsg = ref('')
const loading = ref(false)

const formRef = ref()
const form = reactive({
  password: '',
  confirmPassword: ''
})

const checkPassword = (_rule: any, value: string, callback: any) => {
  if (value !== form.password) {
    callback(new Error('两次密码不一致'))
  } else {
    callback()
  }
}

const rules = {
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码不少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: checkPassword, trigger: 'blur' }
  ]
}

onMounted(() => {
  token.value = (route.query.token as string) || ''
  phone.value = (route.query.phone as string) || ''
  if (!token.value || !phone.value) {
    phase.value = 'error'
    errorMsg.value = '激活链接参数不完整，请联系管理员重新发送'
    return
  }
  // 参数存在 → 显示设置密码界面
  phase.value = 'setPassword'
})

const handleActivate = async () => {
  try {
    await formRef.value?.validate()
  } catch { return }

  loading.value = true
  try {
    await activateStaff(token.value, phone.value, form.password)
    phase.value = 'success'
  } catch (e: any) {
    phase.value = 'error'
    errorMsg.value = e?.message || '激活失败，请检查链接是否有效或已过期'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.activation-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.activation-card {
  width: 420px;
  padding: 20px;
}
.loading-box, .result-box { text-align: center; padding: 20px; }
.loading-box p { margin-top: 16px; color: #909399; }
.result-box h2 { margin: 20px 0 8px 0; }
.result-box p { color: #606266; }
.subtitle { text-align: center; color: #409eff; font-size: 16px; margin-bottom: 0; }
.submit-btn { width: 100%; margin-top: 8px; }
.hint { color: #909399; font-size: 13px; text-align: center; margin-top: 16px; }
</style>
