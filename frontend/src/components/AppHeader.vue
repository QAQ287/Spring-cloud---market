<template>
  <el-header class="app-header">
    <div class="header-content">
      <!-- Logo -->
      <h1 class="logo" @click="$router.push('/')">Maket电商</h1>

      <!-- 搜索框 -->
      <el-autocomplete
        v-model="searchKeyword"
        :fetch-suggestions="querySearch"
        placeholder="搜索商品"
        class="search-input"
        prefix-icon="Search"
        clearable
        @select="handleSearch"
        @keyup.enter="handleSearch"
        @focus="showHistory = true"
        @blur="hideHistory"
      >
        <template #suffix>
          <el-icon class="search-btn" @click="handleSearch"><Search /></el-icon>
        </template>
      </el-autocomplete>

      <!-- 搜索历史下拉 -->
      <div class="search-history" v-show="showHistory && searchHistory.length > 0">
        <div class="history-header">
          <span>搜索历史</span>
          <el-button type="primary" link size="small" @click="clearHistory">清空</el-button>
        </div>
        <div class="history-tags">
          <el-tag
            v-for="(item, index) in searchHistory.slice(0, 8)"
            :key="index"
            class="history-tag"
            @click="searchByHistory(item)"
          >
            {{ item }}
          </el-tag>
        </div>
      </div>

      <!-- 用户操作区 -->
      <div class="user-actions">
        <!-- 未登录 -->
        <template v-if="!userStore.token">
          <el-button @click="$router.push('/login')">登录</el-button>
          <el-button class="register-btn" @click="$router.push('/login')">注册</el-button>
        </template>

        <!-- 已登录 -->
        <template v-else>
          <el-dropdown trigger="click" @command="handleCommand">
            <div class="user-info">
              <el-avatar :size="32" :src="userStore.userInfo?.avatar || ''" />
              <span class="user-name">{{ userStore.userInfo?.nickname || '用户' }}</span>
              <el-icon><ArrowDown /></el-icon>
            </div>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="orders">
                  <el-icon><Document /></el-icon>
                  我的订单
                </el-dropdown-item>
                <el-dropdown-item command="profile">
                  <el-icon><User /></el-icon>
                  个人中心
                </el-dropdown-item>
                <el-dropdown-item command="settings">
                  <el-icon><Setting /></el-icon>
                  账号设置
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">
                  <el-icon><SwitchButton /></el-icon>
                  退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>

        <!-- 购物车 -->
        <el-badge :value="cartCount" :hidden="cartCount === 0" :max="99" class="cart-badge">
          <el-button @click="$router.push('/cart')">
            <el-icon><ShoppingCart /></el-icon>
            购物车
          </el-button>
        </el-badge>
      </div>
    </div>
  </el-header>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search, ArrowDown, Document, User, Setting, SwitchButton, ShoppingCart } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { searchSuggest } from '@/api/product'
import { getCartList } from '@/api/cart'

const router = useRouter()
const userStore = useUserStore()

const searchKeyword = ref('')
const showHistory = ref(false)
const cartCount = ref(0)
const searchHistory = ref<string[]>([])

onMounted(() => {
  loadCartCount()
  loadSearchHistory()
})

const loadCartCount = async () => {
  if (!userStore.token) return
  try {
    const res = await getCartList()
    cartCount.value = res.data?.length || 0
  } catch (error) {
    console.error(error)
  }
}

const loadSearchHistory = () => {
  const history = localStorage.getItem('searchHistory')
  if (history) {
    searchHistory.value = JSON.parse(history)
  }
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

const handleSearch = (item?: any) => {
  const keyword = item?.value || searchKeyword.value
  if (keyword) {
    // 保存搜索历史
    saveSearchHistory(keyword)
    searchKeyword.value = keyword
    router.push({ path: '/search', query: { keyword } })
  }
}

const saveSearchHistory = (keyword: string) => {
  const history = searchHistory.value.filter(h => h !== keyword)
  history.unshift(keyword)
  searchHistory.value = history.slice(0, 10)
  localStorage.setItem('searchHistory', JSON.stringify(searchHistory.value))
}

const searchByHistory = (keyword: string) => {
  searchKeyword.value = keyword
  handleSearch()
}

const clearHistory = () => {
  searchHistory.value = []
  localStorage.removeItem('searchHistory')
}

const hideHistory = () => {
  setTimeout(() => {
    showHistory.value = false
  }, 200)
}

const handleCommand = (command: string) => {
  switch (command) {
    case 'orders':
      router.push('/orders')
      break
    case 'profile':
      router.push('/profile')
      break
    case 'settings':
      router.push('/profile/settings')
      break
    case 'logout':
      userStore.logout()
      ElMessage.success('已退出登录')
      router.push('/')
      break
  }
}

// 暴露方法供父组件调用
defineExpose({
  loadCartCount
})
</script>

<style scoped>
.app-header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.1);
  height: 60px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 30px;
  height: 100%;
  padding: 0 15px;
}

.logo {
  color: var(--mk-primary);
  font-size: 24px;
  font-weight: 700;
  cursor: pointer;
  margin: 0;
  white-space: nowrap;
}

/* 注册按钮：暖橙点缀色（转化点） */
.register-btn {
  background: var(--mk-accent) !important;
  border-color: var(--mk-accent) !important;
  color: #fff !important;
  transition: background 0.2s, border-color 0.2s;
}

.register-btn:hover {
  background: var(--mk-accent-dark) !important;
  border-color: var(--mk-accent-dark) !important;
}

.search-input {
  flex: 1;
  max-width: 500px;
  position: relative;
}

.search-btn {
  cursor: pointer;
  padding: 5px;
}

.search-btn:hover {
  color: var(--mk-primary);
}

.search-history {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 4px;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.1);
  padding: 12px;
  z-index: 2000;
}

.history-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  font-size: 13px;
  color: #909399;
}

.history-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.history-tag {
  cursor: pointer;
}

.history-tag:hover {
  color: var(--mk-primary);
  border-color: var(--mk-primary);
}

.user-actions {
  display: flex;
  gap: 10px;
  align-items: center;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 5px 10px;
  border-radius: 4px;
}

.user-info:hover {
  background: #f5f7fa;
}

.user-name {
  max-width: 100px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.cart-badge {
  margin-left: 10px;
}

/* 移动端适配 */
@media (max-width: 768px) {
  .header-content {
    gap: 10px;
  }

  .logo {
    font-size: 18px;
  }

  .search-input {
    max-width: none;
  }

  .user-name {
    display: none;
  }

  .user-actions .el-button {
    padding: 8px 12px;
  }

  .user-actions .el-button span:not(.el-icon) {
    display: none;
  }

  .cart-badge {
    margin-left: 0;
  }
}

@media (max-width: 480px) {
  .header-content {
    padding: 0 10px;
  }

  .logo {
    font-size: 16px;
  }
}
</style>
