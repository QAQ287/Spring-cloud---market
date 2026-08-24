<template>
  <div class="product-list-container">
    <div class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <el-autocomplete
          v-model="keyword"
          :fetch-suggestions="querySearch"
          placeholder="搜索商品"
          class="search-input"
          prefix-icon="Search"
          clearable
          @select="handleSearch"
          @keyup.enter="handleSearch"
        />
        <el-button @click="$router.push('/cart')">购物车</el-button>
      </div>
    </div>

    <div class="main-content">
      <div class="filter-bar">
        <div class="breadcrumb">
          <span class="breadcrumb-item" @click="$router.push('/')">首页</span>
          <span class="breadcrumb-separator">/</span>
          <span class="breadcrumb-item">商品列表</span>
          <template v-if="currentCategoryName">
            <span class="breadcrumb-separator">/</span>
            <span class="breadcrumb-item active">{{ currentCategoryName }}</span>
          </template>
        </div>

        <div class="sort-tabs">
          <el-radio-group v-model="sort" @change="loadProducts">
            <el-radio-button label="">综合</el-radio-button>
            <el-radio-button label="sales">销量</el-radio-button>
            <el-radio-button label="price_asc">价格升序</el-radio-button>
            <el-radio-button label="price_desc">价格降序</el-radio-button>
            <el-radio-button label="new">最新</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <div v-loading="loading" class="product-grid">
        <el-row :gutter="20" v-if="products.length > 0">
          <el-col :span="6" v-for="product in products" :key="product.id">
            <el-card class="product-card" shadow="hover" @click="viewProduct(product.id)">
              <img :src="product.mainImage" class="product-image" />
              <h4 class="product-name">{{ product.name }}</h4>
              <p class="product-subtitle">{{ product.subtitle }}</p>
              <div class="product-info">
                <span class="product-price">¥{{ product.price }}</span>
                <span class="product-sales">销量 {{ product.sales }}</span>
              </div>
            </el-card>
          </el-col>
        </el-row>

        <div v-else-if="!loading" class="empty-products">
          <el-empty description="暂无商品" />
        </div>

        <div class="pagination" v-if="total > 0">
          <el-pagination
            v-model:current-page="page"
            v-model:page-size="size"
            :total="total"
            layout="prev, pager, next"
            @current-change="loadProducts"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { getProductList, getCategoryTree, searchSuggest } from '@/api/product'

const route = useRoute()
const router = useRouter()

const keyword = ref((route.query.keyword as string) || '')
const sort = ref('')
const page = ref(1)
const size = ref(12)
const total = ref(0)
const products = ref<any[]>([])
const loading = ref(false)
const currentCategoryName = ref('')
const allCategories = ref<any[]>([])

const loadProducts = async () => {
  loading.value = true
  try {
    const params: any = { page: page.value, size: size.value }
    if (route.query.categoryId) params.categoryId = route.query.categoryId
    if (keyword.value) params.keyword = keyword.value
    if (sort.value) params.sort = sort.value
    const res = await getProductList(params)
    products.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const findCategoryName = (cats: any[], id: number): string => {
  for (const cat of cats) {
    if (cat.id === id) return cat.name
    if (cat.children && cat.children.length > 0) {
      const found = findCategoryName(cat.children, id)
      if (found) return found
    }
  }
  return ''
}

const loadCategoryName = async () => {
  if (!route.query.categoryId) {
    currentCategoryName.value = ''
    return
  }
  if (allCategories.value.length === 0) {
    try {
      const res = await getCategoryTree()
      allCategories.value = res.data
    } catch (e) {
      console.error(e)
    }
  }
  currentCategoryName.value = findCategoryName(allCategories.value, Number(route.query.categoryId))
}

const handleSearch = (item?: any) => {
  const val = item?.value || keyword.value
  keyword.value = val
  page.value = 1
  router.push({ path: '/products', query: { keyword: val } })
}

const querySearch = async (queryString: string, cb: any) => {
  if (!queryString || queryString.length < 1) {
    cb([])
    return
  }
  try {
    const res = await searchSuggest(queryString)
    const suggestions = (res.data || []).map((item: string) => ({ value: item }))
    cb(suggestions)
  } catch (error) {
    cb([])
  }
}

const viewProduct = (id: number) => {
  router.push(`/product/${id}`)
}

watch(() => route.query, () => {
  keyword.value = (route.query.keyword as string) || ''
  page.value = 1
  loadProducts()
  loadCategoryName()
})

onMounted(() => {
  loadProducts()
  loadCategoryName()
})
</script>

<style scoped>
.product-list-container {
  min-height: 100vh;
  background: #f5f5f5;
}

.header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  padding: 0 20px;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 20px;
  height: 60px;
}

.logo {
  color: #409eff;
  font-size: 24px;
  cursor: pointer;
  margin: 0;
}

.search-input {
  flex: 1;
  max-width: 500px;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 20px;
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
  background: #fff;
  padding: 15px 20px;
  border-radius: 4px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
}

.breadcrumb-item {
  color: #606266;
  cursor: pointer;
}

.breadcrumb-item:hover {
  color: #409eff;
}

.breadcrumb-item.active {
  color: #303133;
  cursor: default;
}

.breadcrumb-separator {
  color: #c0c4cc;
}

.sort-tabs {
  display: flex;
  gap: 10px;
}

.product-grid {
  min-height: 400px;
}

.empty-products {
  padding: 60px 0;
  background: #fff;
  border-radius: 4px;
}

.product-card {
  cursor: pointer;
  transition: transform 0.3s;
  margin-bottom: 20px;
}

.product-card:hover {
  transform: translateY(-5px);
}

.product-image {
  width: 100%;
  height: 200px;
  object-fit: cover;
}

.product-name {
  margin: 10px 0 5px;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-subtitle {
  color: #999;
  font-size: 12px;
  margin: 0 0 10px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-info {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.product-price {
  color: #ff4d4f;
  font-size: 18px;
  font-weight: bold;
}

.product-sales {
  color: #999;
  font-size: 12px;
}

.pagination {
  margin-top: 30px;
  display: flex;
  justify-content: center;
  padding: 20px;
  background: #fff;
  border-radius: 4px;
}
</style>
