<template>
  <div class="overview-container">
    <h3>个人概览</h3>

    <!-- 订单状态卡片 -->
    <el-card class="section-card">
      <template #header>
        <div class="section-header">
          <span>我的订单</span>
          <el-button type="primary" link @click="$router.push('/orders')">查看全部</el-button>
        </div>
      </template>
      <el-row :gutter="20">
        <el-col :span="6" v-for="item in orderStatusList" :key="item.status">
          <div class="order-status-card" @click="goToOrders(item.status)">
            <el-badge :value="item.count" :hidden="item.count === 0" :max="99">
              <el-icon :size="32">
                <component :is="item.icon" />
              </el-icon>
            </el-badge>
            <p>{{ item.label }}</p>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 资产信息 -->
    <el-card class="section-card">
      <template #header>
        <span>我的资产</span>
      </template>
      <el-row :gutter="20">
        <el-col :span="8">
          <div class="asset-card" @click="$router.push('/profile/points')">
            <div class="asset-value">{{ pointsInfo.points || 0 }}</div>
            <div class="asset-label">积分余额</div>
            <div class="asset-extra" v-if="pointsInfo.level">
              <el-tag size="small" type="warning">{{ pointsInfo.level.levelName }}</el-tag>
            </div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="asset-card" @click="$router.push('/profile/coupons')">
            <div class="asset-value">{{ couponCount }}</div>
            <div class="asset-label">可用优惠券</div>
          </div>
        </el-col>
        <el-col :span="8">
          <div class="asset-card" @click="$router.push('/profile/favorite')">
            <div class="asset-value">{{ favoriteCount }}</div>
            <div class="asset-label">我的收藏</div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 快捷入口 -->
    <el-card class="section-card">
      <template #header>
        <span>快捷入口</span>
      </template>
      <el-row :gutter="20">
        <el-col :span="4" v-for="entry in quickEntries" :key="entry.path">
          <div class="quick-entry" @click="$router.push(entry.path)">
            <el-icon :size="28" :color="entry.color">
              <component :is="entry.icon" />
            </el-icon>
            <p>{{ entry.label }}</p>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 最近浏览 -->
    <el-card class="section-card" v-if="recentProducts.length > 0">
      <template #header>
        <div class="section-header">
          <span>最近浏览</span>
          <el-button type="primary" link @click="$router.push('/profile/history')">更多</el-button>
        </div>
      </template>
      <el-row :gutter="20">
        <el-col :span="6" v-for="product in recentProducts" :key="product.id">
          <el-card class="product-card" shadow="hover" @click="$router.push(`/product/${product.id}`)">
            <img :src="product.mainImage" class="product-image" />
            <h4 class="product-name">{{ product.name }}</h4>
            <p class="product-price">¥{{ product.price }}</p>
          </el-card>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, shallowRef, markRaw } from 'vue'
import { useRouter } from 'vue-router'
import { Wallet, Ticket, Star, Location, Document, Coin, Bell, Setting } from '@element-plus/icons-vue'
import { getPointsInfo } from '@/api/points'
import { getUserCoupons } from '@/api/coupon'
import { getFavoriteList } from '@/api/favorite'
import { getOrderStats } from '@/api/order'
import { getBrowseHistory } from '@/api/behavior'

const router = useRouter()

// 订单状态
const orderStatusList = reactive([
  { status: 0, label: '待付款', count: 0, icon: shallowRef(Wallet) },
  { status: 1, label: '待发货', count: 0, icon: shallowRef(Document) },
  { status: 2, label: '待收货', count: 0, icon: shallowRef(Location) },
  { status: 3, label: '待评价', count: 0, icon: shallowRef(Star) }
])

// 资产信息
const pointsInfo = ref<any>({})
const couponCount = ref(0)
const favoriteCount = ref(0)

// 最近浏览商品
const recentProducts = ref<any[]>([])

// 快捷入口
const quickEntries = [
  { label: '收货地址', path: '/profile/address', icon: markRaw(Location), color: '#409eff' },
  { label: '我的收藏', path: '/profile/favorite', icon: markRaw(Star), color: '#f56c6c' },
  { label: '优惠券', path: '/profile/coupons', icon: markRaw(Ticket), color: '#e6a23c' },
  { label: '积分等级', path: '/profile/points', icon: markRaw(Coin), color: '#67c23a' },
  { label: '消息通知', path: '/profile/messages', icon: markRaw(Bell), color: '#909399' },
  { label: '账号设置', path: '/profile/settings', icon: markRaw(Setting), color: '#606266' }
]

onMounted(() => {
  loadPointsInfo()
  loadCouponCount()
  loadFavoriteCount()
  loadOrderStats()
  loadRecentProducts()
})

const loadPointsInfo = async () => {
  try {
    const res = await getPointsInfo()
    pointsInfo.value = res.data || {}
  } catch (error) {
    console.error(error)
  }
}

const loadCouponCount = async () => {
  try {
    const res = await getUserCoupons()
    // 只统计未使用的优惠券
    couponCount.value = (res.data || []).filter((item: any) => item.status === 0).length
  } catch (error) {
    console.error(error)
  }
}

const loadFavoriteCount = async () => {
  try {
    const res = await getFavoriteList(1, 1, 0)
    favoriteCount.value = res.data?.total || 0
  } catch (error) {
    console.error(error)
  }
}

const loadOrderStats = async () => {
  try {
    const res = await getOrderStats()
    const stats = res.data || {}
    const counts: Record<number, number> = {
      0: Number(stats.unpaid) || 0,
      1: Number(stats.unshipped) || 0,
      2: Number(stats.shipped) || 0,
      3: Number(stats.completed) || 0
    }
    orderStatusList.forEach(item => {
      item.count = counts[item.status] || 0
    })
  } catch (error) {
    console.error(error)
  }
}

const loadRecentProducts = async () => {
  try {
    const res = await getBrowseHistory(1, 4)
    recentProducts.value = (res.data?.records || []).map((item: any) => ({
      id: item.productId,
      name: item.productName,
      mainImage: item.productImage,
      price: item.productPrice
    }))
  } catch (error) {
    console.error(error)
  }
}

const goToOrders = (status: number) => {
  router.push({ path: '/orders', query: { status: String(status) } })
}
</script>

<style scoped>
.overview-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.overview-container h3 {
  margin-bottom: 20px;
}

.section-card {
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-status-card {
  text-align: center;
  padding: 20px;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.3s;
}

.order-status-card:hover {
  background: #f5f7fa;
}

.order-status-card p {
  margin-top: 10px;
  color: #606266;
  font-size: 14px;
}

.asset-card {
  text-align: center;
  padding: 20px;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.3s;
  border: 1px solid #ebeef5;
}

.asset-card:hover {
  background: #f5f7fa;
  border-color: #409eff;
}

.asset-value {
  font-size: 32px;
  font-weight: bold;
  color: #ff4d4f;
}

.asset-label {
  margin-top: 8px;
  color: #909399;
  font-size: 14px;
}

.asset-extra {
  margin-top: 8px;
}

.quick-entry {
  text-align: center;
  padding: 15px;
  cursor: pointer;
  border-radius: 8px;
  transition: background 0.3s;
}

.quick-entry:hover {
  background: #f5f7fa;
}

.quick-entry p {
  margin-top: 8px;
  font-size: 13px;
  color: #606266;
}

.product-card {
  cursor: pointer;
  margin-bottom: 20px;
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
}
</style>
