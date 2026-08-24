<template>
  <div class="coupon-container">
    <h3>优惠券中心</h3>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="可领取" name="available">
        <el-row :gutter="20" v-if="availableCoupons.length > 0">
          <el-col :span="8" v-for="coupon in availableCoupons" :key="coupon.id">
            <el-card class="coupon-card" :class="{ received: isReceived(coupon.id) }">
              <div class="coupon-value">
                <span v-if="coupon.type === 1">{{ (coupon.discountRate * 10).toFixed(1) }}折</span>
                <span v-else>¥{{ coupon.discountAmount }}</span>
              </div>
              <h4>{{ coupon.name }}</h4>
              <p class="coupon-condition" v-if="coupon.minAmount > 0">满 ¥{{ coupon.minAmount }} 可用</p>
              <p class="coupon-time">有效期：{{ formatTime(coupon.startTime) }} 至 {{ formatTime(coupon.endTime) }}</p>
              <el-button
                v-if="!isReceived(coupon.id)"
                type="primary"
                @click="receive(coupon.id)"
                :loading="receivingId === coupon.id"
              >
                立即领取
              </el-button>
              <el-button v-else type="info" disabled>已领取</el-button>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-else description="暂无可领取的优惠券" />
      </el-tab-pane>

      <el-tab-pane label="我的优惠券" name="mine">
        <el-row :gutter="20" v-if="userCoupons.length > 0">
          <el-col :span="8" v-for="coupon in userCoupons" :key="coupon.id">
            <el-card class="coupon-card" :class="{ used: coupon.status === 1, expired: coupon.status === 2 }">
              <div class="coupon-value">
                <span v-if="coupon.type === 1">{{ (coupon.discountRate * 10).toFixed(1) }}折</span>
                <span v-else>¥{{ coupon.discountAmount }}</span>
              </div>
              <h4>{{ coupon.name }}</h4>
              <p class="coupon-condition" v-if="coupon.minAmount > 0">满 ¥{{ coupon.minAmount }} 可用</p>
              <p class="coupon-status">{{ getCouponStatusText(coupon.status) }}</p>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-else description="暂无优惠券" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAvailableCoupons, receiveCoupon, getUserCoupons } from '@/api/coupon'

const activeTab = ref('available')
const availableCoupons = ref<any[]>([])
const userCoupons = ref<any[]>([])
const receivingId = ref<number | null>(null)

onMounted(() => {
  loadAvailableCoupons()
  loadUserCoupons()
})

const loadAvailableCoupons = async () => {
  try {
    const res = await getAvailableCoupons()
    availableCoupons.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

const loadUserCoupons = async () => {
  try {
    const res = await getUserCoupons()
    userCoupons.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

const receive = async (couponId: number) => {
  receivingId.value = couponId
  try {
    await receiveCoupon(couponId)
    ElMessage.success('领取成功')
    // 刷新可领取列表和我的优惠券列表
    await Promise.all([loadAvailableCoupons(), loadUserCoupons()])
  } catch (error) {
    console.error(error)
  } finally {
    receivingId.value = null
  }
}

const getCouponStatusText = (status?: number) => {
  const texts: Record<number, string> = {
    0: '未使用',
    1: '已使用',
    2: '已过期'
  }
  return texts[status || 0] || '未知'
}

// 判断优惠券是否已领取（在可领取列表中标记已领取的券）
const isReceived = (couponId: number) => {
  return userCoupons.value.some((item: any) => item.couponId === couponId)
}

const formatTime = (time?: string) => {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}
</script>

<style scoped>
.coupon-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.coupon-container h3 {
  margin-bottom: 20px;
}

.coupon-card {
  margin-bottom: 20px;
  text-align: center;
}

.coupon-value {
  font-size: 32px;
  color: #ff4d4f;
  font-weight: bold;
  margin-bottom: 10px;
}

.coupon-condition {
  color: #666;
  font-size: 14px;
}

.coupon-time {
  color: #999;
  font-size: 12px;
  margin: 10px 0;
}

.coupon-status {
  color: #409eff;
  margin-top: 10px;
}

.coupon-card.used .coupon-value,
.coupon-card.used .coupon-status {
  color: #999;
}

.coupon-card.expired .coupon-value,
.coupon-card.expired .coupon-status {
  color: #ccc;
}

.coupon-card.received {
  opacity: 0.6;
}

.coupon-card.received .coupon-value {
  color: #999;
}
</style>
