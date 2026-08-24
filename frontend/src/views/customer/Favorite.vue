<template>
  <div class="favorite-container">
    <div class="favorite-header">
      <h3>我的收藏</h3>
      <el-button v-if="favorites.length > 0" @click="toggleManageMode">
        {{ manageMode ? '完成' : '管理' }}
      </el-button>
    </div>

    <div v-if="favorites.length > 0">
      <!-- 批量操作栏 -->
      <div v-if="manageMode" class="batch-actions">
        <el-checkbox v-model="selectAll" @change="handleSelectAll">全选</el-checkbox>
        <el-button type="danger" :disabled="selectedIds.length === 0" @click="batchDelete">
          取消收藏 ({{ selectedIds.length }})
        </el-button>
      </div>

      <!-- 商品列表 -->
      <el-row :gutter="20">
        <el-col :span="6" v-for="item in favorites" :key="item.id">
          <div class="favorite-card-wrapper">
            <el-card class="favorite-card" shadow="hover" @click="!manageMode && viewProduct(item.productId)">
              <!-- 选择框（管理模式） -->
              <el-checkbox
                v-if="manageMode"
                v-model="selectedIds"
                :value="item.id"
                class="select-checkbox"
                @click.stop
              />
              <!-- 取消收藏按钮 -->
              <el-button
                v-if="!manageMode"
                class="unfavorite-btn"
                type="danger"
                :icon="Delete"
                circle
                size="small"
                @click.stop="handleUnfavorite(item)"
              />
              <img :src="item.productImage" class="product-image" />
              <h4 class="product-name">{{ item.productName }}</h4>
              <div class="product-info">
                <p class="product-price">¥{{ item.productPrice }}</p>
                <el-tag v-if="item.status === 0" type="success" size="small">在售</el-tag>
                <el-tag v-else-if="item.status === 1" type="info" size="small">已下架</el-tag>
                <el-tag v-else-if="item.status === 2" type="warning" size="small">售罄</el-tag>
              </div>
            </el-card>
          </div>
        </el-col>
      </el-row>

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

    <el-empty v-else description="暂无收藏">
      <el-button type="primary" @click="$router.push('/')">去逛逛</el-button>
    </el-empty>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete } from '@element-plus/icons-vue'
import { getFavoriteList, toggleFavorite } from '@/api/favorite'

const router = useRouter()

const favorites = ref<any[]>([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = ref(12)
const total = ref(0)

// 管理模式
const manageMode = ref(false)
const selectedIds = ref<number[]>([])

const selectAll = computed({
  get: () => selectedIds.value.length === favorites.value.length && favorites.value.length > 0,
  set: () => {}
})

onMounted(() => {
  loadFavorites()
})

const loadFavorites = async () => {
  loading.value = true
  try {
    const res = await getFavoriteList(currentPage.value, pageSize.value, 0)
    favorites.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const toggleManageMode = () => {
  manageMode.value = !manageMode.value
  selectedIds.value = []
}

const handleSelectAll = (val: boolean) => {
  if (val) {
    selectedIds.value = favorites.value.map(item => item.id)
  } else {
    selectedIds.value = []
  }
}

const viewProduct = (productId: number) => {
  router.push(`/product/${productId}`)
}

const handleUnfavorite = async (item: any) => {
  try {
    await ElMessageBox.confirm('确定要取消收藏该商品吗？', '提示', { type: 'warning' })
    await toggleFavorite(item.productId, 0)
    ElMessage.success('已取消收藏')
    loadFavorites()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const batchDelete = async () => {
  try {
    await ElMessageBox.confirm(`确定要取消收藏选中的 ${selectedIds.value.length} 个商品吗？`, '提示', { type: 'warning' })
    // 批量取消收藏
    for (const id of selectedIds.value) {
      const item = favorites.value.find(f => f.id === id)
      if (item) {
        await toggleFavorite(item.productId, 0)
      }
    }
    ElMessage.success('已取消收藏')
    selectedIds.value = []
    loadFavorites()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const handlePageChange = (page: number) => {
  currentPage.value = page
  loadFavorites()
}
</script>

<style scoped>
.favorite-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.favorite-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 20px;
}

.favorite-header h3 {
  margin: 0;
}

.batch-actions {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 15px;
  padding: 10px;
  background: #f5f7fa;
  border-radius: 4px;
}

.favorite-card-wrapper {
  position: relative;
  margin-bottom: 20px;
}

.favorite-card {
  cursor: pointer;
  position: relative;
}

.select-checkbox {
  position: absolute;
  top: 10px;
  left: 10px;
  z-index: 10;
}

.unfavorite-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  z-index: 10;
  opacity: 0;
  transition: opacity 0.3s;
}

.favorite-card:hover .unfavorite-btn {
  opacity: 1;
}

.product-image {
  width: 100%;
  height: 180px;
  object-fit: cover;
}

.product-name {
  margin: 10px 0 5px;
  font-size: 14px;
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
  font-size: 16px;
  font-weight: bold;
  margin: 0;
}

.pagination {
  margin-top: 20px;
  justify-content: center;
}
</style>
