<template>
  <div class="product-add">
    <el-card>
      <template #header>
        <span>{{ isEdit ? '编辑商品' : '新增商品' }}</span>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" class="product-form">
        <!-- 基本信息 -->
        <el-divider content-position="left">基本信息</el-divider>
        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="商品名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入商品名称" maxlength="100" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="副标题" prop="subtitle">
              <el-input v-model="form.subtitle" placeholder="请输入商品副标题" maxlength="200" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="12">
            <el-form-item label="商品分类" prop="categoryId">
              <el-cascader
                v-model="form.categoryId"
                :options="categoryOptions"
                :props="{ checkStrictly: true, value: 'id', label: 'name', emitPath: false }"
                placeholder="请选择分类"
                clearable
                style="width: 100%;"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="品牌" prop="brandId">
              <el-select v-model="form.brandId" placeholder="请选择品牌" clearable style="width: 100%;">
                <el-option v-for="b in brandList" :key="b.id" :label="b.name" :value="b.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 价格信息 -->
        <el-divider content-position="left">价格与库存</el-divider>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="销售价格" prop="price">
              <el-input-number v-model="form.price" :min="0" :precision="2" :step="0.01" style="width: 100%;" placeholder="0.00" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="市场价格">
              <el-input-number v-model="form.marketPrice" :min="0" :precision="2" :step="0.01" style="width: 100%;" placeholder="0.00" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="成本价">
              <el-input-number v-model="form.costPrice" :min="0" :precision="2" :step="0.01" style="width: 100%;" placeholder="0.00" />
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="总库存" prop="totalStock">
              <el-input-number v-model="form.totalStock" :min="0" style="width: 100%;" placeholder="0" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="商品重量(kg)">
              <el-input-number v-model="form.weight" :min="0" :precision="2" :step="0.1" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 商品图片 -->
        <el-divider content-position="left">商品图片</el-divider>
        <el-form-item label="商品主图">
          <div class="image-upload">
            <div v-for="(img, idx) in form.mainImages" :key="idx" class="image-item">
              <el-image :src="img" fit="cover" style="width: 120px; height: 120px;" />
              <el-button type="danger" circle size="small" class="image-delete" @click="removeImage(idx)">
                <el-icon><Close /></el-icon>
              </el-button>
              <el-radio v-if="idx === 0" v-model="form.mainImageIndex" :label="0" class="image-main-label">主图</el-radio>
            </div>
            <div class="image-add" @click="triggerImageUpload">
              <el-icon size="30"><Plus /></el-icon>
              <input ref="imageInputRef" type="file" accept="image/*" style="display:none;" @change="handleImageUpload" />
            </div>
          </div>
        </el-form-item>

        <el-form-item label="轮播图">
          <el-input v-model="form.bannerImagesStr" placeholder="多张图片URL用英文逗号分隔">
            <template #prepend>
              <el-button @click="triggerBannerUpload">上传</el-button>
            </template>
          </el-input>
        </el-form-item>

        <!-- 图文详情 -->
        <el-divider content-position="left">图文描述</el-divider>
        <el-form-item label="商品描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="简短描述" maxlength="500" show-word-limit />
        </el-form-item>
        <el-form-item label="图文详情">
          <el-input v-model="form.detail" type="textarea" :rows="8" placeholder="支持HTML格式的商品详情" />
        </el-form-item>

        <!-- 规格参数 -->
        <el-divider content-position="left">规格参数</el-divider>
        <el-form-item label="规格参数">
          <div class="spec-params">
            <div v-for="(item, idx) in specParams" :key="idx" class="spec-param-row">
              <el-input v-model="item.key" placeholder="参数名" style="width: 180px;" />
              <el-input v-model="item.value" placeholder="参数值" style="width: 280px; margin: 0 8px;" />
              <el-button type="danger" link @click="specParams.splice(idx, 1)">删除</el-button>
            </div>
            <el-button type="primary" link @click="specParams.push({ key: '', value: '' })">
              <el-icon><Plus /></el-icon> 添加参数
            </el-button>
          </div>
        </el-form-item>

        <!-- SKU信息 -->
        <el-divider content-position="left">SKU 信息</el-divider>
        <el-form-item label="商品规格">
          <div class="sku-list">
            <div v-for="(sku, idx) in form.skuList" :key="idx" class="sku-item">
              <el-card shadow="hover" size="small">
                <el-row :gutter="12">
                  <el-col :span="8">
                    <el-form-item label-width="60px" label="规格名">
                      <el-input v-model="sku.specName" placeholder="如: 红色-大码" size="small" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="4">
                    <el-form-item label-width="60px" label="价格">
                      <el-input-number v-model="sku.price" :min="0" :precision="2" size="small" style="width: 100%;" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="4">
                    <el-form-item label-width="60px" label="库存">
                      <el-input-number v-model="sku.stock" :min="0" size="small" style="width: 100%;" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="4">
                    <el-form-item label-width="60px" label="编码">
                      <el-input v-model="sku.skuCode" placeholder="SKU编码" size="small" />
                    </el-form-item>
                  </el-col>
                  <el-col :span="4" style="display:flex; align-items:center; justify-content:flex-end;">
                    <el-button type="danger" size="small" link @click="removeSku(idx)">删除</el-button>
                  </el-col>
                </el-row>
                <el-form-item label="图片" label-width="60px">
                  <el-input v-model="sku.image" placeholder="SKU图片URL" size="small" />
                </el-form-item>
              </el-card>
            </div>
            <el-button style="width:100%;" @click="addSku">
              <el-icon><Plus /></el-icon> 添加SKU
            </el-button>
          </div>
        </el-form-item>

        <!-- 价格保护 -->
        <el-divider content-position="left">价格保护与上架设置</el-divider>
        <el-row :gutter="20">
          <el-col :span="6">
            <el-form-item label="最低保护价">
              <el-input-number v-model="form.minPrice" :min="0" :precision="2" style="width:100%;" placeholder="营销活动不低于此价" />
              <div style="font-size:11px;color:#999;">营销活动中的折扣价不会低于此价格</div>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="运费模板">
              <el-select v-model="form.freightTemplateId" placeholder="请选择" style="width:100%;">
                <el-option v-for="item in freightOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="规格模板">
              <el-select v-model="selectedSpecTemplate" placeholder="选择模板快速填充" style="width:100%;" clearable @change="applySpecTemplate">
                <el-option label="服装通用（颜色/尺码）" value="clothing" />
                <el-option label="鞋类（颜色/尺码）" value="shoes" />
                <el-option label="电子产品（颜色/容量）" value="electronics" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="是否新品">
              <el-switch v-model="form.isNew" :active-value="1" :inactive-value="0" active-text="是" inactive-text="否" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="20">
          <el-col :span="8">
            <el-form-item label="上架状态">
              <el-radio-group v-model="publishMode">
                <el-radio value="draft">保存为草稿</el-radio>
                <el-radio value="now">立即上架</el-radio>
                <el-radio value="schedule">定时上架</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8" v-if="publishMode === 'schedule'">
            <el-form-item label="上架时间">
              <el-date-picker v-model="form.scheduleTime" type="datetime" placeholder="选择上架时间" value-format="YYYY-MM-DD HH:mm:ss" style="width:100%;" />
            </el-form-item>
          </el-col>
        </el-row>

        <!-- 提交按钮 -->
        <div class="form-footer">
          <el-button @click="$router.back()">取消</el-button>
          <el-button v-if="publishMode === 'draft'" type="info" :loading="saving" @click="handleSaveDraft">保存草稿</el-button>
          <el-button v-else type="primary" :loading="saving" @click="handleSave">保存商品</el-button>
          <el-button v-if="publishMode !== 'draft'" type="success" :loading="saving" @click="handlePublish">
            {{ publishMode === 'schedule' ? '设置定时上架' : '立即上架' }}
          </el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createProduct, updateProduct } from '@/api/merchant'
import { getFreightTemplates } from '@/api/product'
import { getProductDetail } from '@/api/product'
import { getCategoryTree, getBrandList } from '@/api/product'
import { uploadProductImage } from '@/api/file'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const saving = ref(false)
const isEdit = computed(() => !!route.params.id)
const imageInputRef = ref()

const specParams = reactive<{ key: string; value: string }[]>([])
const categoryOptions = ref<any[]>([])
const brandList = ref<any[]>([])
const freightOptions = ref<{ label: string; value: number }[]>([
  { label: '包邮', value: 0 },
  { label: '按件计费', value: 1 },
  { label: '按重计费', value: 2 }
])

const publishMode = ref<'draft' | 'now' | 'schedule'>('now')
const selectedSpecTemplate = ref('')

const rules = {
  name: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择商品分类', trigger: 'change' }],
  price: [{ required: true, message: '请输入销售价格', trigger: 'blur' }],
  totalStock: [{ required: true, message: '请输入总库存', trigger: 'blur' }]
}

interface SkuForm {
  specName: string
  price: number
  stock: number
  skuCode: string
  image: string
}

const form = reactive({
  id: null as number | null,
  name: '',
  subtitle: '',
  categoryId: null as number | null,
  brandId: null as number | null,
  price: 0,
  marketPrice: 0,
  costPrice: 0,
  minPrice: 0 as number | null,
  totalStock: 0,
  weight: 0,
  sort: 0,
  mainImages: [] as string[],
  mainImageIndex: 0,
  bannerImagesStr: '',
  description: '',
  detail: '',
  freightTemplateId: 0,
  status: 0,
  isNew: 0,
  scheduleTime: null as string | null,
  skuList: [] as SkuForm[]
})

onMounted(async () => {
  try {
    const res = await getCategoryTree()
    categoryOptions.value = res.data || []
  } catch (e) {
    console.error('获取分类失败', e)
  }

  try {
    const res = await getBrandList()
    brandList.value = res.data || []
  } catch (e) {
    console.error('获取品牌列表失败', e)
  }

  try {
    const res = await getFreightTemplates()
    const list = res.data || []
    if (list.length) {
      freightOptions.value = [
        { label: '包邮', value: 0 },
        ...list.map((item: any) => ({
          label: `${item.name}（¥${Number(item.fee).toFixed(2)}）`,
          value: Number(item.id)
        }))
      ]
    }
  } catch (e) {
    console.error('获取运费模板失败', e)
  }

  if (isEdit.value) {
    await loadProduct()
  }
})

const loadProduct = async () => {
  try {
    // 关键修复：不要用 Number() 转换 ID，雪花算法长 ID 超过 JS Number 安全范围会精度丢失
    // 例如 "2070209361768853506" 经 Number() 转换后变成 "2070209361768853500"
    const id = route.params.id as string
    const res = await getProductDetail(id)
    const data = res.data
    if (data) {
      form.id = data.id || id
      form.name = data.name || ''
      form.subtitle = data.subtitle || ''
      form.categoryId = data.categoryId || null
      form.brandId = data.brandId || null
      form.price = data.price || 0
      form.marketPrice = data.marketPrice || data.originalPrice || 0
      form.costPrice = data.costPrice || 0
      form.minPrice = data.minPrice || 0
      form.totalStock = data.totalStock || 0
      form.weight = data.weight || 0
      form.sort = data.sort || 0
      form.mainImages = data.mainImages || (data.mainImage ? [data.mainImage] : [])
      form.mainImageIndex = data.mainImageIndex || 0
      form.bannerImagesStr = data.bannerImagesStr || data.images || ''
      form.description = data.description || ''
      form.detail = data.detail || ''
      form.freightTemplateId = data.freightTemplateId || 0
      form.status = data.status || 0
      form.isNew = data.isNew || 0
      form.scheduleTime = data.scheduleTime || null
      form.skuList = data.skuList || []
      // 根据状态设定发布模式
      if (data.scheduleTime) {
        publishMode.value = 'schedule'
      } else if (data.status === 1) {
        publishMode.value = 'now'
      } else {
        publishMode.value = 'draft'
      }
    }
  } catch (e) {
    ElMessage.error('加载商品信息失败')
  }
}

const addSku = () => {
  form.skuList.push({ specName: '', price: 0, stock: 0, skuCode: '', image: '' })
}

const removeSku = (idx: number) => {
  form.skuList.splice(idx, 1)
}

const uploadingImage = ref(false)

const triggerImageUpload = () => {
  imageInputRef.value?.click()
}

const triggerBannerUpload = () => {
  // 触发轮播图上传
  const input = document.createElement('input')
  input.type = 'file'
  input.accept = 'image/*'
  input.onchange = async (e: Event) => {
    const target = e.target as HTMLInputElement
    if (target.files?.length) {
      try {
        const res = await uploadProductImage(target.files[0])
        const raw = res.data
        const url = typeof raw === 'string' ? raw : raw?.url
        if (url) {
          const existingUrls = form.bannerImagesStr ? form.bannerImagesStr.split(',').filter(Boolean) : []
          existingUrls.push(url)
          form.bannerImagesStr = existingUrls.join(',')
          ElMessage.success('轮播图上传成功')
        }
      } catch (err: any) {
        ElMessage.error(err?.data?.msg || '上传失败')
      }
    }
  }
  input.click()
}

const handleImageUpload = async (e: Event) => {
  const input = e.target as HTMLInputElement
  if (input.files?.length) {
    uploadingImage.value = true
    try {
      const res = await uploadProductImage(input.files[0])
      const raw = res.data
      const url = typeof raw === 'string' ? raw : raw?.url
      if (url) {
        form.mainImages.push(url)
        ElMessage.success('图片上传成功')
      }
    } catch (err: any) {
      ElMessage.error(err?.data?.msg || '上传失败')
    } finally {
      uploadingImage.value = false
      input.value = '' // 清除input以允许重新选择同一文件
    }
  }
}

const removeImage = (idx: number) => {
  form.mainImages.splice(idx, 1)
}

/** 规格模板快速填充 */
const applySpecTemplate = (template: string) => {
  form.skuList = []
  if (template === 'clothing') {
    form.skuList = [
      { specName: '红色-S', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '红色-M', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '红色-L', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '蓝色-S', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '蓝色-M', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '蓝色-L', price: 0, stock: 0, skuCode: '', image: '' }
    ]
  } else if (template === 'shoes') {
    form.skuList = [
      { specName: '黑色-38', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '黑色-39', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '黑色-40', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '黑色-41', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '黑色-42', price: 0, stock: 0, skuCode: '', image: '' }
    ]
  } else if (template === 'electronics') {
    form.skuList = [
      { specName: '深空灰-128G', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '深空灰-256G', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '银色-128G', price: 0, stock: 0, skuCode: '', image: '' },
      { specName: '银色-256G', price: 0, stock: 0, skuCode: '', image: '' }
    ]
  }
}

/** 保存为草稿 */
const handleSaveDraft = async () => {
  // 草稿跳过必填校验
  saving.value = true
  try {
    const params: any = {
      id: form.id, // 编辑时传id
      name: form.name,
      subtitle: form.subtitle,
      categoryId: form.categoryId,
      brandId: form.brandId,
      price: form.price,
      marketPrice: form.marketPrice,
      costPrice: form.costPrice,
      minPrice: form.minPrice,
      totalStock: form.totalStock,
      weight: form.weight,
      sort: form.sort,
      mainImages: form.mainImages,
      mainImage: form.mainImages[0] || '',
      bannerImagesStr: form.bannerImagesStr,
      description: form.description,
      detail: form.detail,
      freightTemplateId: form.freightTemplateId,
      isNew: form.isNew,
      skuList: form.skuList,
      specParams: JSON.stringify(specParams),
      status: 0, // 草稿=下架
      isDraft: true
    }
    if (isEdit.value) {
      await updateProduct(params)
    } else {
      await createProduct(params)
    }
    ElMessage.success('草稿已保存')
    router.push('/merchant/product/list')
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}

/** 保存商品（不立即上架） */
const handleSave = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const params: any = {
      id: form.id, // 编辑时传id
      name: form.name,
      subtitle: form.subtitle,
      categoryId: form.categoryId,
      brandId: form.brandId,
      price: form.price,
      marketPrice: form.marketPrice,
      costPrice: form.costPrice,
      minPrice: form.minPrice,
      totalStock: form.totalStock,
      weight: form.weight,
      sort: form.sort,
      mainImages: form.mainImages,
      mainImage: form.mainImages[0] || '',
      bannerImagesStr: form.bannerImagesStr,
      description: form.description,
      detail: form.detail,
      freightTemplateId: form.freightTemplateId,
      isNew: form.isNew,
      skuList: form.skuList,
      specParams: JSON.stringify(specParams),
      status: 0
    }
    if (isEdit.value) {
      await updateProduct(params)
    } else {
      await createProduct(params)
    }
    ElMessage.success('商品保存成功')
    router.push('/merchant/product/list')
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '保存失败')
  } finally {
    saving.value = false
  }
}

/** 上架（立即或定时） */
const handlePublish = async () => {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  saving.value = true
  try {
    const params: any = {
      id: form.id, // 编辑时传id
      name: form.name,
      subtitle: form.subtitle,
      categoryId: form.categoryId,
      brandId: form.brandId,
      price: form.price,
      marketPrice: form.marketPrice,
      costPrice: form.costPrice,
      minPrice: form.minPrice,
      totalStock: form.totalStock,
      weight: form.weight,
      sort: form.sort,
      mainImages: form.mainImages,
      mainImage: form.mainImages[0] || '',
      bannerImagesStr: form.bannerImagesStr,
      description: form.description,
      detail: form.detail,
      freightTemplateId: form.freightTemplateId,
      isNew: form.isNew,
      skuList: form.skuList,
      specParams: JSON.stringify(specParams),
      status: 1, // 上架
      isDraft: false,
      scheduleTime: publishMode.value === 'schedule' ? form.scheduleTime : null
    }
    if (isEdit.value) {
      await updateProduct(params)
    } else {
      await createProduct(params)
    }
    const msg = publishMode.value === 'schedule'
      ? `商品已保存，将在 ${form.scheduleTime} 自动上架`
      : '商品已发布并上架'
    ElMessage.success(msg)
    router.push('/merchant/product/list')
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '操作失败')
  } finally {
    saving.value = false
  }
}
</script>

<style scoped>
.product-form {
  max-width: 1000px;
}

.image-upload {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.image-item {
  position: relative;
  width: 120px;
  height: 120px;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  overflow: hidden;
}

.image-delete {
  position: absolute;
  top: 2px;
  right: 2px;
  width: 20px;
  height: 20px;
  font-size: 12px;
}

.image-main-label {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  text-align: center;
  background: rgba(0,0,0,0.5);
  color: #fff;
  font-size: 12px;
  padding: 2px 0;
  margin: 0;
}

.image-add {
  width: 120px;
  height: 120px;
  border: 1px dashed #dcdfe6;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: #c0c4cc;
}

.image-add:hover {
  border-color: #409eff;
  color: #409eff;
}

.spec-params {
  width: 100%;
}

.spec-param-row {
  display: flex;
  align-items: center;
  margin-bottom: 8px;
}

.sku-list {
  width: 100%;
}

.sku-item {
  margin-bottom: 12px;
}

.form-footer {
  text-align: center;
  padding-top: 30px;
  border-top: 1px solid #ebeef5;
}

.form-footer .el-button {
  margin: 0 10px;
}
</style>
