<template>
  <div class="home-container">
    <!-- 公共头部 -->
    <AppHeader ref="appHeaderRef" />

    <!-- 主体内容 -->
    <el-main class="main-content">
      <!-- 分类导航 + Banner 区域 -->
      <div class="hero-section">
        <!-- 左侧分类（大屏显示） -->
        <div class="category-sidebar hide-on-small" v-loading="categoryLoading">
          <div class="category-header">
            <el-icon><Menu /></el-icon>
            <span>全部商品分类</span>
          </div>
          <div class="category-list">
            <el-empty v-if="!categoryLoading && categories.length === 0" description="暂无分类" :image-size="40" />
            <div
              v-else
              v-for="(cat, index) in flattenCategories"
              :key="index"
              class="category-item"
              @click="handleCategoryClick(cat)"
            >
              <span class="category-name">{{ cat.name }}</span>
              <el-icon class="arrow"><ArrowRight /></el-icon>
            </div>
          </div>
        </div>

        <!-- 右侧主区域 -->
        <div class="hero-main">
          <!-- 热搜词 -->
          <div class="hot-keywords" v-if="hotKeywords.length > 0">
            <span class="hot-label">
              <el-icon><Search /></el-icon>
              热搜
            </span>
            <div class="hot-list">
              <span
                v-for="(kw, idx) in hotKeywords"
                :key="kw"
                class="hot-keyword"
                :class="{ 'hot-top': idx < 3 }"
                @click="searchByHot(kw)"
              >
                <span class="hot-rank" v-if="idx < 3">{{ idx + 1 }}</span>
                {{ kw }}
              </span>
            </div>
          </div>

          <!-- 小屏分类横向滚动 -->
          <div class="category-scroll hide-on-large" v-if="flattenCategories.length > 0">
            <div class="scroll-track">
              <span
                v-for="(cat, index) in flattenCategories"
                :key="index"
                class="scroll-item"
                @click="handleCategoryClick(cat)"
              >{{ cat.name }}</span>
            </div>
          </div>

          <!-- Banner轮播图 -->
          <el-carousel height="340px" class="banner-carousel" v-if="banners.length > 0" :interval="4000">
            <el-carousel-item v-for="(banner, index) in banners" :key="banner.id">
              <!-- 有图才渲染 img，空 URL 走品牌渐变占位（防破图） -->
              <img
                v-if="banner.imageUrl"
                :src="banner.imageUrl"
                class="banner-image"
                @click="banner.linkUrl && $router.push(banner.linkUrl)"
              />
              <div v-else class="banner-item" :class="`banner-item-${(index % 3) + 1}`">
                <div class="banner-text">
                  <h2>{{ banner.title || '精选好物' }}</h2>
                  <p>品质甄选 · 天天低价</p>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
          <!-- 占位Banner -->
          <el-carousel height="340px" class="banner-carousel" v-else :interval="4000">
            <el-carousel-item v-for="i in 3" :key="i">
              <div class="banner-item" :class="`banner-item-${i}`">
                <div class="banner-text">
                  <h2>{{ ['夏日促销', '新品上市', '会员专享'][i-1] }}</h2>
                  <p>精选好物 限时优惠</p>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>
      </div>

      <!-- 服务保障横条 -->
      <div class="service-strip">
        <div class="service-item">
          <el-icon class="service-icon"><Medal /></el-icon>
          <div class="service-text">
            <b>正品保障</b>
            <span>品牌直供 · 假一赔十</span>
          </div>
        </div>
        <div class="service-item">
          <el-icon class="service-icon"><Van /></el-icon>
          <div class="service-text">
            <b>极速物流</b>
            <span>多仓直发 · 次日送达</span>
          </div>
        </div>
        <div class="service-item">
          <el-icon class="service-icon"><RefreshLeft /></el-icon>
          <div class="service-text">
            <b>7天无理由</b>
            <span>在线退换 · 极速到账</span>
          </div>
        </div>
        <div class="service-item">
          <el-icon class="service-icon"><Service /></el-icon>
          <div class="service-text">
            <b>品质售后</b>
            <span>专属客服 · 全程跟进</span>
          </div>
        </div>
      </div>

      <!-- 推荐商品 -->
      <div class="recommend-section">
        <div class="section-header">
          <div class="title-bar"></div>
          <h2 class="section-title">热门推荐</h2>
          <span class="section-subtitle">为你精选</span>
          <span class="section-more" @click="viewMore">
            查看更多
            <el-icon><ArrowRight /></el-icon>
          </span>
        </div>

        <el-row :gutter="16" v-loading="productLoading">
          <el-col :xs="12" :sm="8" :md="6" :lg="6" :xl="4" v-for="product in products" :key="product.id">
            <div class="product-card" @click="viewProduct(product.id)">
              <div class="product-image-wrap">
                <img :src="product.mainImage" class="product-image" />
                <div class="quick-actions">
                  <button
                    class="action-btn cart-btn"
                    @click.stop="addToCart(product)"
                    :disabled="product.adding"
                  >
                    <el-icon><ShoppingCart /></el-icon>
                    <span v-if="!product.adding">加购</span>
                    <span v-else>...</span>
                  </button>
                  <button
                    class="action-btn fav-btn"
                    :class="{ active: product.isFavorite }"
                    @click.stop="toggleFavorite(product)"
                  >
                    <el-icon><Star v-if="!product.isFavorite" /><StarFilled v-else /></el-icon>
                  </button>
                </div>
              </div>
              <div class="product-info">
                <h4 class="product-name">{{ product.name }}</h4>
                <div class="product-meta">
                  <span class="product-price">
                    <span class="price-symbol">¥</span>{{ product.price }}
                  </span>
                  <span class="product-sales">已售{{ product.sales }}</span>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
        <!-- 紧凑空状态：有出路 -->
        <div class="empty-compact" v-if="!productLoading && products.length === 0">
          <el-empty description="暂无商品" :image-size="110" />
          <el-button type="primary" round @click="viewMore">去逛逛</el-button>
        </div>
      </div>
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Menu, ArrowRight, Search, ShoppingCart, Star, StarFilled, Medal, Van, RefreshLeft, Service } from '@element-plus/icons-vue'
import AppHeader from '@/components/AppHeader.vue'
import { useUserStore } from '@/stores/user'
import { getRecommendProducts, getCategoryTree, getHotKeywords, getSkuList } from '@/api/product'
import { addToCart as addToCartApi } from '@/api/cart'
import { toggleFavorite as toggleFavoriteApi } from '@/api/favorite'
import { getBannerList } from '@/api/banner'

const router = useRouter()
const userStore = useUserStore()

const appHeaderRef = ref()
const categories = ref<any[]>([])
const products = ref<any[]>([])
const hotKeywords = ref<string[]>([])
const banners = ref<any[]>([])
const categoryLoading = ref(false)
const productLoading = ref(false)

// 扁平化分类（只取一级分类用于侧边栏和横向滚动）
const flattenCategories = computed(() => {
  const result: any[] = []
  categories.value.forEach(cat => {
    result.push(cat)
    if (cat.children && cat.children.length > 0) {
      cat.children.forEach((child: any) => {
        result.push({ ...child, name: `— ${child.name}` })
      })
    }
  })
  return result.slice(0, 15)
})

onMounted(() => {
  loadCategories()
  loadRecommendProducts()
  loadHotKeywords()
  loadBanners()
})

const loadCategories = async () => {
  categoryLoading.value = true
  try {
    const res = await getCategoryTree()
    categories.value = res.data || []
  } catch (error) {
    console.error(error)
  } finally {
    categoryLoading.value = false
  }
}

const loadRecommendProducts = async () => {
  productLoading.value = true
  try {
    const res = await getRecommendProducts(8)
    products.value = (res.data || []).map((p: any) => ({ ...p, adding: false, isFavorite: false }))
  } catch (error) {
    console.error(error)
  } finally {
    productLoading.value = false
  }
}

const loadHotKeywords = async () => {
  try {
    const res = await getHotKeywords()
    hotKeywords.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

const loadBanners = async () => {
  try {
    const res = await getBannerList('home')
    banners.value = res.data || []
  } catch (error) {
    console.error('Banner加载失败，使用占位数据:', error)
    banners.value = [
      { id: 1, title: '夏日促销', imageUrl: '', linkUrl: '/products', position: 'home', sort: 1 },
      { id: 2, title: '新品上市', imageUrl: '', linkUrl: '/products', position: 'home', sort: 2 },
      { id: 3, title: '会员专享', imageUrl: '', linkUrl: '/products', position: 'home', sort: 3 }
    ]
  }
}

const searchByHot = (keyword: string) => {
  router.push({ path: '/search', query: { keyword } })
}

const handleCategoryClick = (data: any) => {
  router.push({ path: '/products', query: { categoryId: data.id } })
}

// 查看更多 / 去逛逛
const viewMore = () => {
  router.push('/products')
}

const viewProduct = (id: number) => {
  router.push(`/product/${id}`)
}

const addToCart = async (product: any) => {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  product.adding = true
  try {
    // 获取第一个SKU作为默认规格
    const skuRes = await getSkuList(product.id)
    const skus = skuRes.data || []
    const firstSku = skus.length > 0 ? skus[0] : null
    await addToCartApi({
      skuId: firstSku ? firstSku.id : product.id,
      spuId: product.id,
      productName: product.name,
      image: firstSku ? firstSku.image : product.mainImage,
      price: firstSku ? firstSku.price : product.price,
      quantity: 1,
      storeId: product.storeId,
      storeName: product.storeName
    })
    ElMessage.success('已加入购物车')
    appHeaderRef.value?.loadCartCount()
  } catch (error) {
    console.error(error)
  } finally {
    product.adding = false
  }
}

const toggleFavorite = async (product: any) => {
  if (!userStore.token) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  try {
    await toggleFavoriteApi(product.id, product.isFavorite ? 1 : 0)
    product.isFavorite = !product.isFavorite
    ElMessage.success(product.isFavorite ? '已收藏' : '已取消收藏')
  } catch (error) {
    console.error(error)
  }
}
</script>

<style scoped>
.home-container {
  min-height: 100vh;
  background: var(--mk-bg);
}

.main-content {
  max-width: 1360px;
  margin: 0 auto;
  padding: 16px 20px 40px;
}

/* ===== Hero 区域：分类 + Banner ===== */
.hero-section {
  display: flex;
  gap: 16px;
  margin-bottom: 24px;
}

/* 左侧分类侧边栏 */
.category-sidebar {
  width: 220px;
  flex-shrink: 0;
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.06);
}

.category-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background: linear-gradient(135deg, #1f2937 0%, #111827 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
}

.category-list {
  padding: 6px 0;
  max-height: 296px;
  overflow-y: auto;
}

.category-list::-webkit-scrollbar {
  width: 4px;
}

.category-list::-webkit-scrollbar-thumb {
  background: #ddd;
  border-radius: 2px;
}

.category-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 16px;
  cursor: pointer;
  transition: all 0.2s;
  border-left: 3px solid transparent;
}

.category-item:hover {
  background: var(--mk-primary-light);
  border-left-color: var(--mk-primary);
  padding-left: 19px;
}

.category-name {
  font-size: 13px;
  color: #333;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.category-item .arrow {
  font-size: 12px;
  color: #c0c4cc;
  opacity: 0;
  transition: opacity 0.2s;
}

.category-item:hover .arrow {
  opacity: 1;
}

/* 右侧主区域 */
.hero-main {
  flex: 1;
  min-width: 0;
}

/* 热搜词 */
.hot-keywords {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 14px;
  background: #fff;
  border-radius: 8px;
  margin-bottom: 12px;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.hot-label {
  display: flex;
  align-items: center;
  gap: 4px;
  color: var(--mk-accent);
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.hot-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.hot-keyword {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #606266;
  font-size: 13px;
  padding: 4px 10px;
  border-radius: 14px;
  cursor: pointer;
  transition: all 0.2s;
}

.hot-keyword:hover {
  color: var(--mk-primary);
  background: var(--mk-primary-light);
}

.hot-keyword.hot-top {
  color: var(--mk-accent-dark);
  font-weight: 600;
}

.hot-rank {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  background: var(--mk-accent);
  color: #fff;
  border-radius: 50%;
  font-size: 11px;
  font-weight: 700;
}

/* 小屏分类横向滚动 */
.category-scroll {
  margin-bottom: 12px;
  overflow: hidden;
  background: #fff;
  border-radius: 8px;
  padding: 8px 0;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.04);
}

.scroll-track {
  display: flex;
  gap: 8px;
  padding: 0 12px;
  overflow-x: auto;
  scrollbar-width: none;
}

.scroll-track::-webkit-scrollbar {
  display: none;
}

.scroll-item {
  flex-shrink: 0;
  padding: 6px 14px;
  background: #f5f5f5;
  border-radius: 16px;
  font-size: 13px;
  color: #333;
  cursor: pointer;
  transition: all 0.2s;
  white-space: nowrap;
}

.scroll-item:hover {
  background: var(--mk-primary);
  color: #fff;
}

/* Banner */
.banner-carousel {
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.1);
}

.banner-image {
  width: 100%;
  height: 100%;
  object-fit: cover;
  cursor: pointer;
}

.banner-item {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
}

.banner-item-1 {
  background: linear-gradient(135deg, #2563eb 0%, #60a5fa 100%);
}

.banner-item-2 {
  background: linear-gradient(135deg, #1e3a8a 0%, #2563eb 100%);
}

.banner-item-3 {
  background: linear-gradient(135deg, #f97316 0%, #fdba74 100%);
}

.banner-text {
  text-align: center;
}

.banner-text h2 {
  font-size: 36px;
  margin: 0 0 8px;
  font-weight: 700;
}

.banner-text p {
  font-size: 16px;
  opacity: 0.9;
  margin: 0;
}

/* ===== 服务保障横条 ===== */
.service-strip {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  background: var(--mk-surface);
  border-radius: var(--mk-radius-lg);
  padding: 20px 40px;
  margin-bottom: 24px;
  box-shadow: var(--mk-shadow-card);
}

.service-item {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.service-icon {
  font-size: 30px;
  color: var(--mk-primary);
  flex-shrink: 0;
}

.service-text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  white-space: nowrap;
}

.service-text b {
  font-size: 15px;
  color: var(--mk-text);
  font-weight: 600;
}

.service-text span {
  font-size: 12px;
  color: var(--mk-text-muted);
}

/* ===== 推荐商品区域 ===== */
.recommend-section {
  background: var(--mk-surface);
  border-radius: var(--mk-radius-lg);
  padding: 24px;
  box-shadow: var(--mk-shadow-card);
}

.section-header {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.title-bar {
  width: 4px;
  height: 22px;
  background: var(--mk-primary);
  border-radius: 2px;
}

.section-title {
  margin: 0;
  font-size: 22px;
  color: #333;
  font-weight: 700;
}

.section-subtitle {
  color: #999;
  font-size: 13px;
}

/* 查看更多：推到最右侧 */
.section-more {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: var(--mk-text-secondary);
  font-size: 13px;
  cursor: pointer;
  transition: color 0.2s;
}

.section-more:hover {
  color: var(--mk-primary);
}

/* 紧凑空状态 */
.empty-compact {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  padding: 8px 0;
}

/* 商品卡片 */
.product-card {
  background: #fff;
  border-radius: 8px;
  overflow: hidden;
  cursor: pointer;
  transition: all 0.3s;
  margin-bottom: 16px;
  border: 1px solid #f0f0f0;
}

.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 24px rgba(37, 99, 235, 0.14);
  border-color: var(--mk-primary-lighter);
}

.product-image-wrap {
  position: relative;
  width: 100%;
  padding-top: 100%;
  overflow: hidden;
  background: #fafafa;
}

.product-image {
  position: absolute;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.4s;
}

.product-card:hover .product-image {
  transform: scale(1.08);
}

.quick-actions {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  display: flex;
  opacity: 0;
  transition: opacity 0.3s;
  background: linear-gradient(transparent, rgba(0, 0, 0, 0.5));
  padding: 12px 8px 8px;
  gap: 6px;
}

.product-card:hover .quick-actions {
  opacity: 1;
}

.action-btn {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  padding: 6px;
  border: none;
  border-radius: 4px;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.cart-btn {
  background: var(--mk-primary);
  color: #fff;
}

.cart-btn:hover:not(:disabled) {
  background: var(--mk-primary-dark);
}

.cart-btn:disabled {
  background: #ccc;
  cursor: not-allowed;
}

.fav-btn {
  background: rgba(255, 255, 255, 0.9);
  color: #666;
  flex: 0 0 36px;
}

.fav-btn:hover {
  background: #fff;
  color: var(--mk-accent);
}

.fav-btn.active {
  color: var(--mk-accent);
}

.product-info {
  padding: 10px 12px 12px;
}

.product-name {
  margin: 0 0 8px;
  font-size: 13px;
  color: #333;
  line-height: 1.4;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  min-height: 36px;
}

.product-meta {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 6px;
}

.product-price {
  color: var(--mk-danger);
  font-size: 18px;
  font-weight: 700;
  line-height: 1;
}

.price-symbol {
  font-size: 12px;
  margin-right: 1px;
}

.product-sales {
  color: #999;
  font-size: 11px;
  flex-shrink: 0;
}

/* ===== 响应式隐藏类 ===== */
/* 大屏(≥992px)显示，小屏隐藏 */
@media (max-width: 991px) {
  .hide-on-small {
    display: none !important;
  }
}

/* 小屏(<992px)显示，大屏隐藏 */
@media (min-width: 992px) {
  .hide-on-large {
    display: none !important;
  }
}

/* ===== 响应式 ===== */
@media (max-width: 992px) {
  .hero-section {
    flex-direction: column;
  }

  .main-content {
    padding: 12px 12px 32px;
  }
}

@media (max-width: 768px) {
  .main-content {
    padding: 8px 8px 24px;
  }

  .hero-section {
    gap: 10px;
    margin-bottom: 12px;
  }

  /* 服务横条小屏：2x2 网格 */
  .service-strip {
    flex-wrap: wrap;
    padding: 16px 20px;
    gap: 14px;
    margin-bottom: 12px;
  }

  .service-item {
    flex: 0 0 46%;
  }

  .service-icon {
    font-size: 24px;
  }

  .banner-carousel {
    height: 200px !important;
  }

  :deep(.el-carousel__container) {
    height: 200px !important;
  }

  .banner-text h2 {
    font-size: 24px;
  }

  .banner-text p {
    font-size: 13px;
  }

  .recommend-section {
    padding: 16px 12px;
  }

  .section-title {
    font-size: 18px;
  }

  .product-card {
    margin-bottom: 10px;
  }

  .product-info {
    padding: 8px 10px;
  }

  .product-name {
    font-size: 12px;
    min-height: 32px;
  }

  .product-price {
    font-size: 16px;
  }

  .product-sales {
    font-size: 10px;
  }

  .quick-actions {
    opacity: 1;
    padding: 8px 6px 6px;
  }

  .action-btn {
    font-size: 11px;
    padding: 5px;
  }

  .hot-keywords {
    padding: 8px 10px;
    gap: 8px;
  }

  .hot-keyword {
    font-size: 12px;
    padding: 3px 8px;
  }
}

@media (max-width: 480px) {
  .product-price {
    font-size: 14px;
  }

  .product-name {
    font-size: 11px;
  }

  .banner-carousel {
    height: 160px !important;
  }

  :deep(.el-carousel__container) {
    height: 160px !important;
  }
}
</style>
