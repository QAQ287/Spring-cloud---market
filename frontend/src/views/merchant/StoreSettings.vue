<template>
  <div class="store-settings">
    <el-card>
      <template #header><span>店铺设置</span></template>

      <el-form ref="formRef" :model="form" label-width="100px" style="max-width: 600px;">
        <el-divider content-position="left">基本信息</el-divider>
        <el-form-item label="店铺名称">
          <el-input v-model="form.name" placeholder="请输入店铺名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="店铺Logo">
          <div class="logo-upload">
            <el-image v-if="form.logo" :src="form.logo" style="width: 80px; height: 80px; border-radius: 6px;" fit="cover" />
            <div class="logo-actions">
              <el-button size="small" @click="triggerLogoUpload">
                <el-icon><Upload /></el-icon> {{ form.logo ? '更换Logo' : '上传Logo' }}
              </el-button>
              <span class="logo-hint">支持 JPG/PNG/GIF/WebP，不超过2MB</span>
            </div>
            <input ref="logoInputRef" type="file" accept="image/*" style="display:none;" @change="handleLogoUpload" />
            <el-input v-model="form.logo" placeholder="或手动输入Logo图片URL" style="margin-top: 8px;" />
          </div>
        </el-form-item>
        <el-form-item label="店铺描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入店铺描述" maxlength="300" show-word-limit />
        </el-form-item>

        <el-divider content-position="left">联系方式</el-divider>
        <el-form-item label="联系人">
          <el-input v-model="form.contactName" placeholder="联系人姓名" />
        </el-form-item>
        <el-form-item label="联系电话">
          <el-input v-model="form.contactPhone" placeholder="联系电话" />
        </el-form-item>

        <el-divider content-position="left">地址信息</el-divider>
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="省份">
              <el-input v-model="form.province" placeholder="省份" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="城市">
              <el-input v-model="form.city" placeholder="城市" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="区/县">
              <el-input v-model="form.district" placeholder="区/县" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="详细地址">
          <el-input v-model="form.address" placeholder="详细地址" />
        </el-form-item>
        <el-form-item label="营业执照">
          <el-input v-model="form.businessLicense" placeholder="营业执照号" />
        </el-form-item>

        <el-divider content-position="left">店铺评分</el-divider>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-statistic title="综合评分" :value="storeInfo?.score || 0" suffix="分" />
          </el-col>
          <el-col :span="12">
            <el-statistic title="总销量" :value="storeInfo?.sales || 0" suffix="件" />
          </el-col>
        </el-row>
        <el-row :gutter="16" style="margin-top: 16px;">
          <el-col :span="8">
            <el-statistic title="商品数" :value="storeInfo?.productCount || 0" />
          </el-col>
          <el-col :span="8">
            <el-statistic title="服务评分" :value="storeInfo?.serviceScore || 0" />
          </el-col>
          <el-col :span="8">
            <el-statistic title="物流评分" :value="storeInfo?.logisticsScore || 0" />
          </el-col>
        </el-row>

        <div class="form-footer">
          <el-button type="primary" :loading="saving" @click="handleSave">保存设置</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMyStore, updateStore } from '@/api/merchant'
import { uploadImage } from '@/api/file'

const formRef = ref()
const saving = ref(false)
const storeInfo = ref<any>({})
const logoInputRef = ref()
const logoUploading = ref(false)

const form = reactive({
  name: '',
  logo: '',
  description: '',
  contactName: '',
  contactPhone: '',
  province: '',
  city: '',
  district: '',
  address: '',
  businessLicense: ''
})

onMounted(async () => {
  try {
    const res = await getMyStore()
    const d = res.data || {}
    storeInfo.value = d
    Object.assign(form, {
      name: d.name || '',
      logo: d.logo || '',
      description: d.description || '',
      contactName: d.contactName || '',
      contactPhone: d.contactPhone || '',
      province: d.province || '',
      city: d.city || '',
      district: d.district || '',
      address: d.address || '',
      businessLicense: d.businessLicense || ''
    })
  } catch (e) {
    ElMessage.error('获取店铺信息失败')
  }
})

const triggerLogoUpload = () => {
  logoInputRef.value?.click()
}

const handleLogoUpload = async (e: Event) => {
  const input = e.target as HTMLInputElement
  if (!input.files?.length) return
  const file = input.files[0]
  // 前端校验文件大小
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('Logo图片大小不能超过2MB')
    input.value = ''
    return
  }
  logoUploading.value = true
  try {
    const res = await uploadImage(file)
    const raw = res.data
    const url = typeof raw === 'string' ? raw : raw?.url
    if (url) {
      form.logo = url
      ElMessage.success('Logo上传成功')
    }
  } catch (err: any) {
    ElMessage.error(err?.data?.msg || '上传失败')
  } finally {
    logoUploading.value = false
    input.value = ''
  }
}

const handleSave = async () => {
  saving.value = true
  try {
    await updateStore({ ...form })
    ElMessage.success('店铺信息已更新')
    // 刷新store info
    storeInfo.value = { ...storeInfo.value, ...form }
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.logo-upload {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.logo-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 8px;
}

.logo-hint {
  font-size: 12px;
  color: #909399;
}

.form-footer {
  text-align: center;
  padding-top: 30px;
  border-top: 1px solid #ebeef5;
  margin-top: 20px;
}
</style>
