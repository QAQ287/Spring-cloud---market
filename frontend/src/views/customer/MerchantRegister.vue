<template>
  <div class="merchant-register">
    <!-- 顶部导航 -->
    <div class="top-bar">
      <span class="back-link" @click="handleCancel">← 返回首页</span>
      <span class="step-indicator">
        <span :class="['step', phase === 1 ? 'active' : 'done']">① 注册账号</span>
        <span class="step-arrow">→</span>
        <span :class="['step', phase === 2 ? 'active' : '']">② 提交资质</span>
      </span>
    </div>

    <div class="register-body">
      <!-- ============ 阶段一：极简注册 ============ -->
      <el-card v-if="phase === 1" class="phase-card">
        <h2 class="phase-title">商家入驻 — 注册平台账号</h2>
        <p class="phase-desc">注册一个普通平台账号，完成后将引导您提交商家资质</p>

        <el-form
          :model="regForm"
          :rules="regRules"
          ref="regFormRef"
          label-width="0"
          class="phase-form"
        >
          <el-form-item prop="phone">
            <el-input
              v-model="regForm.phone"
              placeholder="请输入手机号"
              prefix-icon="Phone"
              maxlength="11"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="regForm.password"
              type="password"
              placeholder="设置密码（不少于6位）"
              prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item prop="confirmPassword">
            <el-input
              v-model="regForm.confirmPassword"
              type="password"
              placeholder="确认密码"
              prefix-icon="Lock"
              show-password
            />
          </el-form-item>

          <el-form-item prop="captchaCode">
            <div class="captcha-row">
              <el-input
                v-model="regForm.captchaCode"
                placeholder="图形验证码"
                maxlength="4"
                style="flex: 1;"
              />
              <img
                v-if="captchaImage"
                :src="captchaImage"
                class="captcha-img"
                @click="refreshCaptcha"
                title="点击刷新"
              />
              <div v-else class="captcha-placeholder" @click="refreshCaptcha">点击获取</div>
            </div>
          </el-form-item>

          <el-button
            type="primary"
            class="submit-btn"
            @click="handlePhase1Submit"
            :loading="regLoading"
          >
            注册并继续
          </el-button>
        </el-form>

        <div class="phase-footer">
          已有商家账号？
          <el-link type="primary" @click="$router.push('/merchant/login')">去登录</el-link>
        </div>
      </el-card>

      <!-- ============ 阶段二：提交商家资质 ============ -->
      <el-card v-if="phase === 2" class="phase-card">
        <h2 class="phase-title">提交商家资质</h2>
        <p class="phase-desc">{{ regForm.phone }} — 请填写以下资质信息，提交后等待审核</p>

        <el-form
          :model="applyForm"
          :rules="applyRules"
          ref="applyFormRef"
          label-width="130px"
          class="phase-form"
        >
          <el-divider content-position="left">店铺信息</el-divider>

          <el-form-item label="店铺名称" prop="storeName">
            <el-input v-model="applyForm.storeName" placeholder="品牌名称或店铺名" maxlength="50" />
          </el-form-item>

          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="店铺类型" prop="storeType">
                <el-select v-model="applyForm.storeType" placeholder="请选择" style="width: 100%;">
                  <el-option label="个人店铺" value="personal" />
                  <el-option label="企业店铺" value="enterprise" />
                </el-select>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="经营类目" prop="category">
                <el-select v-model="applyForm.category" placeholder="请选择" style="width: 100%;">
                  <el-option label="电子产品" value="electronics" />
                  <el-option label="服装鞋包" value="fashion" />
                  <el-option label="美妆护肤" value="beauty" />
                  <el-option label="食品饮料" value="food" />
                  <el-option label="家居生活" value="home" />
                  <el-option label="母婴用品" value="baby" />
                  <el-option label="运动户外" value="sports" />
                  <el-option label="图书音像" value="books" />
                  <el-option label="其他" value="other" />
                </el-select>
              </el-form-item>
            </el-col>
          </el-row>

          <el-divider content-position="left">企业/个人信息（请如实填写）</el-divider>

          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="法人/本人姓名" prop="legalName">
                <el-input v-model="applyForm.legalName" placeholder="与身份证一致" maxlength="30" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="身份证号" prop="idCardNo">
                <el-input v-model="applyForm.idCardNo" placeholder="18位身份证号码" maxlength="18" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="统一社会信用代码" prop="businessLicense"
            v-if="applyForm.storeType === 'enterprise'">
            <el-input v-model="applyForm.businessLicense" placeholder="18位统一社会信用代码" maxlength="18" />
          </el-form-item>

          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="联系电话" prop="phone">
                <el-input v-model="applyForm.phone" placeholder="常用手机号" maxlength="11" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="电子邮箱">
                <el-input v-model="applyForm.email" placeholder="选填" />
              </el-form-item>
            </el-col>
          </el-row>

          <el-form-item label="店铺地址" prop="address">
            <el-input v-model="applyForm.address" placeholder="省/市/区 + 详细地址" maxlength="200" />
          </el-form-item>

          <el-form-item label="店铺描述" prop="description">
            <el-input
              v-model="applyForm.description"
              type="textarea"
              :rows="3"
              placeholder="简要描述您的店铺经营范围、特色等"
              maxlength="500"
              show-word-limit
            />
          </el-form-item>

          <el-form-item label="资质图片">
            <el-input
              v-model="applyForm.images"
              placeholder="上传后粘贴图片URL，多张用英文逗号分隔（选填）"
            />
            <div style="font-size: 12px; color: #999; margin-top: 4px;">
              支持营业执照、品牌授权书、质检报告等。请上传至图床后粘贴URL。
            </div>
          </el-form-item>

          <el-alert
            type="warning"
            :closable="false"
            show-icon
            style="margin-bottom: 16px;"
          >
            <template #title>
              请确保所填信息真实有效。虚假信息将导致申请被驳回，严重者可能被永久禁止入驻。
            </template>
          </el-alert>

          <el-button
            type="primary"
            class="submit-btn"
            @click="handlePhase2Submit"
            :loading="applyLoading"
          >
            提交入驻申请
          </el-button>
        </el-form>
      </el-card>

      <!-- ============ 阶段三：提交成功 ============ -->
      <el-card v-if="phase === 3" class="phase-card success-card">
        <div class="success-content">
          <el-icon :size="64" color="#67c23a"><SuccessFilled /></el-icon>
          <h2>入驻申请已提交</h2>
          <p class="success-desc">
            您的入驻申请已提交，我们将在 <strong>1-3个工作日</strong> 内完成审核。
          </p>
          <p class="success-desc">
            审核结果将通过短信或电话通知您，您也可以随时登录查看审核进度。
          </p>
          <div style="margin-top: 30px;">
            <el-button type="primary" @click="$router.push('/merchant/login')">去登录</el-button>
            <el-button @click="$router.push('/')">返回首页</el-button>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register, getCaptcha } from '@/api/auth'
import { submitMerchantApply } from '@/api/merchant-apply'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const phase = ref(1)

// ==================== 阶段一：注册 ====================
const regFormRef = ref()
const regLoading = ref(false)
const captchaImage = ref('')

const regForm = reactive({
  phone: '',
  password: '',
  confirmPassword: '',
  captchaKey: '',
  captchaCode: ''
})

const regConfirmValidator = (_rule: any, value: string, callback: any) => {
  if (value !== regForm.password) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const regRules = {
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码不少于6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    { validator: regConfirmValidator, trigger: 'blur' }
  ],
  captchaCode: [{ required: true, message: '请输入验证码', trigger: 'blur' }]
}

const refreshCaptcha = async () => {
  try {
    const res = await getCaptcha()
    regForm.captchaKey = (res as any).data.key
    captchaImage.value = (res as any).data.image
  } catch { /* ignore */ }
}

// ==================== 阶段二：资质 ====================
const applyFormRef = ref()
const applyLoading = ref(false)

const applyForm = reactive({
  storeName: '',
  storeType: 'personal',
  category: '',
  legalName: '',
  idCardNo: '',
  businessLicense: '',
  phone: '',
  email: '',
  address: '',
  description: '',
  images: ''
})

const applyRules = {
  storeName: [{ required: true, message: '请输入店铺名称', trigger: 'blur' }],
  storeType: [{ required: true, message: '请选择店铺类型', trigger: 'change' }],
  category: [{ required: true, message: '请选择经营类目', trigger: 'change' }],
  legalName: [{ required: true, message: '请输入法人/本人姓名', trigger: 'blur' }],
  idCardNo: [
    { required: true, message: '请输入身份证号', trigger: 'blur' },
    { pattern: /^\d{17}[\dXx]$/, message: '身份证号格式不正确', trigger: 'blur' }
  ],
  businessLicense: [
    { required: true, message: '企业店铺必须填写信用代码', trigger: 'blur' }
  ],
  phone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  address: [{ required: true, message: '请输入店铺地址', trigger: 'blur' }],
  description: [{ required: true, message: '请描述店铺经营范围', trigger: 'blur' }]
}

// ==================== 处理函数 ====================

/** 阶段一：注册 */
const handlePhase1Submit = async () => {
  try {
    await regFormRef.value?.validate()
  } catch { return }

  regLoading.value = true
  try {
    // Step 1: 注册账号
    await register({
      username: regForm.phone,
      phone: regForm.phone,
      password: regForm.password,
      confirmPassword: regForm.confirmPassword,
      captchaKey: regForm.captchaKey,
      captchaCode: regForm.captchaCode
    })
    ElMessage.success('账号注册成功')
  } catch (e: any) {
    console.error('注册失败:', e)
    ElMessage.error(e?.message || '注册失败，请检查信息后重试')
    refreshCaptcha()
    regLoading.value = false
    return
  }

  // Step 2: 自动登录（独立 try，登录失败不影响已注册的账号）
  try {
    const { login } = await import('@/api/auth')
    const res = await login({
      username: regForm.phone,
      password: regForm.password
    })
    userStore.setToken((res as any).data.token)
    userStore.setUserInfo((res as any).data)
    // 自动填充联系电话
    applyForm.phone = regForm.phone
    // 进入阶段二
    phase.value = 2
  } catch (e: any) {
    console.error('自动登录失败:', e)
    ElMessage.error('自动登录失败，请前往登录页手动登录后继续提交资质')
  } finally {
    regLoading.value = false
  }
}

/** 阶段二：提交资质 */
const handlePhase2Submit = async () => {
  // 企业店铺才需要校验信用代码
  if (applyForm.storeType !== 'enterprise') {
    applyRules.businessLicense = []
  } else {
    applyRules.businessLicense = [
      { required: true, message: '企业店铺必须填写信用代码', trigger: 'blur' }
    ]
  }

  try {
    await applyFormRef.value?.validate()
  } catch { return }

  applyLoading.value = true
  try {
    await submitMerchantApply({
      storeName: applyForm.storeName,
      storeType: applyForm.storeType,
      category: applyForm.category,
      legalName: applyForm.legalName,
      idCardNo: applyForm.idCardNo,
      businessLicense: applyForm.businessLicense,
      phone: applyForm.phone,
      email: applyForm.email || undefined,
      address: applyForm.address,
      description: applyForm.description,
      images: applyForm.images || undefined
    })
    // 进入阶段三：成功页
    phase.value = 3
  } catch (e: any) {
    console.error('提交入驻申请失败:', e)
    ElMessage.error(e?.message || '提交失败，请检查资质信息后重试')
  } finally {
    applyLoading.value = false
  }
}

const handleCancel = () => {
  if (phase.value === 2) {
    ElMessage.warning('请先完成资质提交，或关闭页面放弃入驻')
    return
  }
  router.push('/')
}

onMounted(() => {
  refreshCaptcha()
})
</script>

<style scoped>
.merchant-register {
  min-height: 100vh;
  background: #f5f7fa;
}

.top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px 40px;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06);
}

.back-link {
  color: #409eff;
  cursor: pointer;
  font-size: 14px;
}
.back-link:hover { text-decoration: underline; }

.step-indicator {
  font-size: 14px;
  color: #909399;
}
.step { padding: 0 8px; }
.step.active { color: #409eff; font-weight: 600; }
.step.done { color: #67c23a; }
.step-arrow { margin: 0 4px; color: #dcdfe6; }

.register-body {
  display: flex;
  justify-content: center;
  padding: 40px 20px;
}

.phase-card {
  width: 600px;
  max-width: 100%;
}

.phase-title {
  text-align: center;
  margin-bottom: 8px;
  color: #303133;
}
.phase-desc {
  text-align: center;
  color: #909399;
  margin-bottom: 30px;
  font-size: 14px;
}

.phase-form {
  padding: 0 20px;
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
}

.phase-footer {
  text-align: center;
  margin-top: 24px;
  font-size: 14px;
  color: #909399;
}

.captcha-row {
  display: flex;
  gap: 10px;
  align-items: center;
  width: 100%;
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

.success-card { text-align: center; padding: 30px 0; }
.success-content { padding: 20px; }
.success-content h2 { margin: 20px 0 16px 0; }
.success-desc { color: #606266; font-size: 15px; margin: 8px 0; }
</style>
