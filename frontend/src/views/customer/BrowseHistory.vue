<template>
  <div class="history-container">
    <div class="history-header">
      <h3>浏览记录</h3>
      <el-popconfirm
        v-if="historyList.length > 0"
        title="确定要清空所有浏览记录吗？"
        @confirm="clearAllHistory"
        confirm-button-text="确定"
        cancel-button-text="取消"
      >
        <template #reference>
          <el-button type="danger" plain size="small">清空记录</el-button>
        </template>
      </el-popconfirm>
    </div>

    <!-- 按日期分组展示 -->
    <div class="history-list" v-loading="loading">
      <div v-for="group in groupedHistory" :key="group.date" class="history-group">
        <h4 class="group-date">{{ group.date }}</h4>
        <el-row :gutter="20">
          <el-col :span="6" v-for="item in group.items" :key="item.id">
            <el-card class="product-card" shadow="hover" @click="viewProduct(item)">
              <img :src="item.productImage" class="product-image" />
              <h4 class="product-name">{{ item.productName }}</h4>
              <p class="product-price">¥{{ item.productPrice }}</p>
              <p class="view-time">{{ formatTime(item.createTime) }}</p>
              <div class="quick-actions">
                <el-button
                  type="primary"
                  size="small"
                  @click.stop="addToCart(item)"
                >
                  加入购物车
                </el-button>
                <el-button
                  type="danger"
                  size="small"
                  plain
                  @click.stop="removeFromHistory(item.id)"
                >
                  删除
                </el-button>
              </div>
            </el-card>
          </el-col>
        </el-row>
      </div>

      <el-empty v-if="!loading && historyList.length === 0" description="暂无浏览记录">
        <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
      </el-empty>
    </div>

    <!-- 分页 -->
    <el-pagination
      v-if="total > pageSize"
      class="pagination"
      background
      layout="prev, pager, next"
      :total="total"
      :page-size="pageSize"
      :current-page="currentPage"
      @current-change="handlePageChange"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getBrowseHistory } from '@/api/behavior'
import { addToCart as addToCartApi } from '@/api/cart'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const historyList = ref<any[]>([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)

// 按日期分组
const groupedHistory = computed(() => {
  const groups: Record<string, any[]> = {}

  historyList.value.forEach(item => {
    const date = formatDate(item.createTime)
    if (!groups[date]) {
      groups[date] = []
    }
    groups[date].push(item)
  })

  return Object.entries(groups).map(([date, items]) => ({
    date,
    items
  }))
})

onMounted(() => {
  loadHistory()
})

const loadHistory = async () => {
  loading.value = true
  try {
    const res = await getBrowseHistory(currentPage.value, pageSize.value)
    historyList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadHistory()
}

const formatDate = (dateStr: string) => {
  if (!dateStr) return ''
  const date = new Date(dateStr)
  const today = new Date()
  const yesterday = new Date(today)
  yesterday.setDate(yesterday.getDate() - 1)

  if (date.toDateString() === today.toDateString()) {
    return '今天'
  } else if (date.toDateString() === yesterday.toDateString()) {
    return '昨天'
  } else {
    return dateStr.split(' ')[0]
  }
}

const formatTime = (dateStr: string) => {
  if (!dateStr) return ''
  return dateStr.split(' ')[1]?.substring(0, 5) || ''
}

const viewProduct = (item: any) => {
  router.push(`/product/${item.productId}`)
}

const addToCart = async (item: any) => {
  if (!userStore.isLogin()) {
    ElMessage.warning('请先登录')
    router.push('/login')
    return
  }
  try {
    await addToCartApi({ productId: item.productId, quantity: 1 })
    ElMessage.success('已加入购物车')
  } catch (error) {
    console.error(error)
  }
}

const removeFromHistory = async (id: number) => {
  // TODO: 调用删除接口
  historyList.value = historyList.value.filter(item => item.id !== id)
  ElMessage.success('已删除')
}

const clearAllHistory = async () => {
  // TODO: 调用清空接口
  historyList.value = []
  total.value = 0
  ElMessage.success('已清空浏览记录')
}
</script>

<style scoped>
.history-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.history-header h3 {
  margin: 0;
}

.history-group {
  margin-bottom: 30px;
}

.group-date {
  color: #909399;
  font-size: 14px;
  margin-bottom: 15px;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
}

.product-card {
  cursor: pointer;
  margin-bottom: 20px;
  position: relative;
  padding-bottom: 50px;
}

.product-card:hover .quick-actions {
  opacity: 1;
}

.product-image {
  width: 100%;
  height: 150px;
  object-fit: cover;
}

.product-name {
  margin: 10px 0 5px;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-price {
  color: #ff4d4f;
  font-size: 16px;
  font-weight: bold;
  margin: 0;
}

.view-time {
  color: #909399;
  font-size: 12px;
  margin: 5px 0 0;
}

.quick-actions {
  position: absolute;
  bottom: 10px;
  left: 10px;
  right: 10px;
  display: flex;
  gap: 8px;
  opacity: 0;
  transition: opacity 0.3s;
}

.quick-actions .el-button {
  flex: 1;
}

.pagination {
  margin-top: 20px;
  justify-content: center;
}
</style>
