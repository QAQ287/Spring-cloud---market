<template>
  <div class="product-detail">
    <!-- 头部导航 -->
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <el-button @click="$router.back()">返回</el-button>
      </div>
    </el-header>

    <el-main class="main-content">
      <el-row :gutter="30">
        <!-- 商品图片 -->
        <el-col :span="12">
          <el-carousel height="500px">
            <el-carousel-item v-for="(img, index) in productImages" :key="index">
              <img :src="img" class="detail-image" />
            </el-carousel-item>
          </el-carousel>
        </el-col>

        <!-- 商品信息 -->
        <el-col :span="12">
          <h1 class="product-title">{{ product.name }}</h1>
          <p class="product-subtitle">{{ product.subtitle }}</p>
          
          <div class="price-section">
            <span class="current-price">¥{{ currentSku?.price || product.price }}</span>
            <span class="original-price" v-if="product.originalPrice">原价: ¥{{ product.originalPrice }}</span>
          </div>

          <div class="sales-info">
            <span>销量: {{ product.sales }}</span>
            <span>库存: {{ currentSku?.stock || 0 }}</span>
          </div>

          <!-- SKU选择 -->
          <div class="sku-section" v-if="skus.length > 0">
            <h4>选择规格</h4>
            <el-radio-group v-model="selectedSkuId">
              <el-radio v-for="sku in skus" :key="sku.id" :label="sku.id" border>
                {{ formatSpecValues(sku.specValues) }} - ¥{{ sku.price }}
              </el-radio>
            </el-radio-group>
          </div>

          <!-- 数量选择 -->
          <div class="quantity-section">
            <h4>购买数量</h4>
            <el-input-number v-model="quantity" :min="1" :max="currentSku?.stock || 10" />
          </div>

          <!-- 操作按钮 -->
          <div class="action-buttons">
            <el-button type="primary" size="large" @click="handleAddToCart">加入购物车</el-button>
            <el-button type="danger" size="large" @click="handleBuyNow">立即购买</el-button>
            <el-button size="large" @click="handleFavorite" :type="isFavorited ? 'warning' : 'default'">
              <el-icon><Star /></el-icon> {{ isFavorited ? '已收藏' : '收藏' }}
            </el-button>
          </div>
        </el-col>
      </el-row>

      <!-- 商品详情 -->
      <el-card class="detail-card" style="margin-top: 30px;">
        <h3>商品详情</h3>
        <div v-html="product.detail" class="product-detail-html"></div>
      </el-card>

      <!-- 评价列表 -->
      <el-card class="detail-card">
        <h3>用户评价 ({{ evaluationCount }})</h3>
        <div v-for="evaluation in evaluations" :key="evaluation.id" class="evaluation-item">
          <div class="eval-header">
            <img :src="evaluation.avatar" class="user-avatar" />
            <span class="user-name">{{ evaluation.nickname }}</span>
            <el-rate v-model="evaluation.rating" disabled />
          </div>
          <p class="eval-content">{{ evaluation.content }}</p>
          <div class="eval-images" v-if="evaluation.images">
            <img v-for="(img, idx) in formatEvalImages(evaluation.images)" :key="idx" :src="img" class="eval-image" />
          </div>
        </div>
        <el-empty v-if="evaluations.length === 0" description="暂无评价" />
      </el-card>

      <!-- 商品问答 -->
      <el-card class="detail-card">
        <h3>商品问答 ({{ questions.length }})</h3>
        <div class="question-input">
          <el-input
            v-model="questionContent"
            type="textarea"
            :rows="2"
            placeholder="请输入您的问题"
            maxlength="200"
            show-word-limit
          />
          <el-button type="primary" @click="handleAskQuestion" :loading="questionLoading" style="margin-top: 10px;">
            提问
          </el-button>
        </div>
        <div v-for="question in questions" :key="question.id" class="question-item">
          <p><strong>问：</strong>{{ question.content }}</p>
          <p class="question-meta">
            <span>{{ question.userName || '匿名用户' }}</span>
            <span>{{ question.createTime }}</span>
          </p>
        </div>
        <el-empty v-if="questions.length === 0" description="暂无问答" />
      </el-card>
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getProductDetail, getSkuList, getEvaluationList } from '@/api/product'
import { getQuestionList, askQuestion } from '@/api/question'
import { addToCart } from '@/api/cart'
import { toggleFavorite, checkFavorite } from '@/api/favorite'
import { tracking } from '@/utils/tracking'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const product = ref<any>({})
const skus = ref<any[]>([])
const selectedSkuId = ref<number>()
const quantity = ref(1)
const evaluations = ref<any[]>([])
const evaluationCount = ref(0)
const isFavorited = ref(false)
const questions = ref<any[]>([])
const questionContent = ref('')
const questionLoading = ref(false)

const productImages = computed(() => {
  if (!product.value.images) return []
  if (Array.isArray(product.value.images)) return product.value.images
  try {
    return JSON.parse(product.value.images)
  } catch (e) {
    return []
  }
})

const currentSku = computed(() => {
  return skus.value.find(sku => sku.id === selectedSkuId.value)
})

const formatSpecValues = (specValues: any) => {
  if (!specValues) return ''
  if (typeof specValues === 'string') {
    try {
      const obj = JSON.parse(specValues)
      return Object.values(obj).join(' / ')
    } catch (e) {
      return specValues
    }
  }
  return Object.values(specValues).join(' / ')
}

const formatEvalImages = (images: any) => {
  if (!images) return []
  if (Array.isArray(images)) return images
  try {
    return JSON.parse(images)
  } catch (e) {
    return []
  }
}

onMounted(() => {
  loadProductDetail()
})

const loadProductDetail = async () => {
  try {
    // 关键修复：不要用 Number() 转换，雪花算法长 ID 会精度丢失
    const id = route.params.id as string
    const detailRes = await getProductDetail(id)
    product.value = detailRes.data || {}

    const skuRes = await getSkuList(id)
    skus.value = skuRes.data || []

    const evalRes = await getEvaluationList(id)
    evaluations.value = evalRes.data?.records || []
    evaluationCount.value = evalRes.data?.total || 0

    const questionRes = await getQuestionList(id)
    questions.value = questionRes.data?.records || []

    if (userStore.token) {
      try {
        const favRes = await checkFavorite(id)
        isFavorited.value = favRes.data === true
      } catch (e) {
        // ignore
      }
    }

    if (skus.value.length > 0) {
      selectedSkuId.value = skus.value[0].id
    }

    // 记录浏览行为
    tracking.viewProduct(id)
  } catch (error) {
    console.error(error)
  }
}

const handleAddToCart = async () => {
  if (!selectedSkuId.value) {
    ElMessage.warning('请选择规格')
    return
  }
  const sku = currentSku.value
  if (!sku) {
    ElMessage.warning('请选择规格')
    return
  }
  try {
    await addToCart({
      skuId: sku.id,
      spuId: product.value.id,
      productName: product.value.name,
      skuSpec: formatSpecValues(sku.specValues),
      image: sku.image || product.value.mainImage,
      price: sku.price,
      quantity: quantity.value,
      stock: sku.stock,
      storeId: product.value.storeId,
      storeName: product.value.storeName
    })
    ElMessage.success('已加入购物车')
  } catch (error) {
    console.error(error)
  }
}

const handleBuyNow = async () => {
  if (!selectedSkuId.value) {
    ElMessage.warning('请选择规格')
    return
  }
  // 跳转到结算页面
  router.push({
    path: '/checkout',
    query: {
      spuId: product.value.id,
      skuId: selectedSkuId.value,
      quantity: quantity.value
    }
  })
}

const handleFavorite = async () => {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  try {
    const res = await toggleFavorite(
      route.params.id as string,
      0,
      product.value.name,
      product.value.mainImage,
      product.value.price
    )
    isFavorited.value = res.data === true
    ElMessage.success(isFavorited.value ? '收藏成功' : '已取消收藏')
  } catch (error) {
    console.error(error)
  }
}

const handleAskQuestion = async () => {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    return
  }
  if (!questionContent.value.trim()) {
    ElMessage.warning('请输入问题内容')
    return
  }
  questionLoading.value = true
  try {
    await askQuestion({
      spuId: route.params.id as string,
      content: questionContent.value.trim(),
      anonymous: 0,
      type: 0
    })
    ElMessage.success('提问成功，等待审核')
    questionContent.value = ''
    const questionRes = await getQuestionList(route.params.id as string)
    questions.value = questionRes.data?.records || []
  } catch (error) {
    console.error(error)
  } finally {
    questionLoading.value = false
  }
}
</script>

<style scoped>
.product-detail {
  min-height: 100vh;
  background: #f5f5f5;
}

.header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.logo {
  color: #409eff;
  font-size: 24px;
  cursor: pointer;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px;
}

.detail-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.product-title {
  font-size: 24px;
  margin-bottom: 10px;
}

.product-subtitle {
  color: #666;
  margin-bottom: 20px;
}

.price-section {
  margin: 20px 0;
}

.current-price {
  font-size: 32px;
  color: #ff4d4f;
  font-weight: bold;
}

.original-price {
  font-size: 16px;
  color: #999;
  text-decoration: line-through;
  margin-left: 10px;
}

.sales-info {
  display: flex;
  gap: 20px;
  color: #666;
  margin-bottom: 20px;
}

.sku-section, .quantity-section {
  margin: 20px 0;
}

.action-buttons {
  display: flex;
  gap: 15px;
  margin-top: 30px;
}

.detail-card {
  margin-top: 20px;
}

.product-detail-html {
  line-height: 1.8;
}

.evaluation-item {
  padding: 20px 0;
  border-bottom: 1px solid #eee;
}

.question-input {
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.question-item {
  padding: 15px 0;
  border-bottom: 1px solid #f5f5f5;
}

.question-item p {
  margin: 5px 0;
}

.question-meta {
  color: #999;
  font-size: 12px;
  display: flex;
  gap: 15px;
}

.eval-header {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.user-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
}

.eval-content {
  color: #333;
  margin: 10px 0;
}

.eval-images {
  display: flex;
  gap: 10px;
}

.eval-image {
  width: 100px;
  height: 100px;
  object-fit: cover;
  border-radius: 4px;
}
</style>
