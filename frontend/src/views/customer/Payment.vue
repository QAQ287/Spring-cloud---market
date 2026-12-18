<template>
  <div class="payment-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>订单支付</h2>
      </div>
    </el-header>

    <el-main class="main-content" v-loading="loading">
      <el-card class="payment-card" v-if="orderSn">
        <div class="pay-info">
          <p class="order-sn">订单编号：{{ orderSn }}</p>
          <p class="pay-amount">
            应付金额：<span class="amount">¥{{ Number(amount).toFixed(2) }}</span>
          </p>
        </div>

        <el-divider />

        <h3>选择支付方式</h3>
        <el-radio-group v-model="payChannel" class="pay-channel">
          <el-radio :value="0">
            <div class="channel-item">
              <el-icon><Wallet /></el-icon>
              <span>微信支付</span>
            </div>
          </el-radio>
          <el-radio :value="1">
            <div class="channel-item">
              <el-icon><Money /></el-icon>
              <span>支付宝</span>
            </div>
          </el-radio>
          <el-radio :value="2">
            <div class="channel-item">
              <el-icon><Coin /></el-icon>
              <span>余额支付{{ balanceText }}</span>
            </div>
          </el-radio>
        </el-radio-group>

        <el-divider />

        <div class="pay-actions">
          <el-button type="danger" size="large" @click="handlePay" :loading="paying">
            确认支付 ¥{{ Number(amount).toFixed(2) }}
          </el-button>
          <el-button size="large" @click="goToOrders">稍后支付</el-button>
        </div>

        <div v-if="payResult" class="pay-result">
          <el-result
            :icon="payResult.success ? 'success' : 'error'"
            :title="payResult.success ? '支付成功' : '支付失败'"
            :sub-title="payResult.message"
          >
            <template #extra>
              <el-button type="primary" @click="goToOrders">查看订单</el-button>
            </template>
          </el-result>
        </div>
      </el-card>

      <el-empty v-else description="缺少订单信息" />
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Wallet, Money, Coin } from '@element-plus/icons-vue'
import { createPayOrder, mockPayNotify, getPayStatus } from '@/api/payment'
import { getBalance } from '@/api/user'

const route = useRoute()
const router = useRouter()

const orderSn = ref('')
const amount = ref(0)
const payChannel = ref(0)
const loading = ref(false)
const paying = ref(false)
const payResult = ref<{ success: boolean; message: string } | null>(null)
const balance = ref<number | null>(null)
const balanceText = computed(() => (balance.value == null ? '' : `（¥${balance.value.toFixed(2)}）`))

onMounted(async () => {
  orderSn.value = (route.query.orderSn as string) || ''
  amount.value = Number(route.query.amount) || 0
  payChannel.value = Number(route.query.payType) || 0
  try {
    const res = await getBalance()
    balance.value = Number(res.data) || 0
  } catch (error) {
    balance.value = null
  }
})

const handlePay = async () => {
  if (!orderSn.value) {
    ElMessage.warning('订单信息缺失')
    return
  }
  paying.value = true
  try {
    const res = await createPayOrder(orderSn.value, amount.value, payChannel.value)
    const payData = res.data || {}
    if (payData.amount != null) {
      amount.value = Number(payData.amount)
    }
    if (payChannel.value === 2) {
      payResult.value = { success: true, message: '余额支付成功' }
    } else {
      await mockPayNotify(orderSn.value, payChannel.value, payData.paySn)
      payResult.value = { success: true, message: '支付成功（模拟）' }
    }

    // 轮询确认支付状态
    await pollPayStatus()

    ElMessage.success('支付成功')
  } catch (error: any) {
    payResult.value = { success: false, message: error?.message || '支付失败' }
  } finally {
    paying.value = false
  }
}

const pollPayStatus = async () => {
  for (let i = 0; i < 5; i++) {
    try {
      const res = await getPayStatus(orderSn.value)
      const payOrder = res.data
      if (payOrder && payOrder.status === 1) {
        return // 支付已确认
      }
    } catch (e) {
      // ignore
    }
    await new Promise(resolve => setTimeout(resolve, 500))
  }
}

const goToOrders = () => {
  router.push('/orders')
}
</script>

<style scoped>
.payment-container {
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
  gap: 20px;
  height: 60px;
}

.logo {
  color: #409eff;
  font-size: 24px;
  cursor: pointer;
  margin: 0;
}

.main-content {
  max-width: 800px;
  margin: 0 auto;
  padding: 30px;
}

.payment-card {
  padding: 20px;
}

.pay-info {
  text-align: center;
  margin-bottom: 20px;
}

.order-sn {
  color: #666;
  font-size: 14px;
}

.pay-amount {
  font-size: 18px;
  margin-top: 10px;
}

.amount {
  color: #ff4d4f;
  font-size: 36px;
  font-weight: bold;
}

.pay-channel {
  display: flex;
  flex-direction: column;
  gap: 15px;
  margin: 20px 0;
}

.channel-item {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 16px;
}

.pay-actions {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 30px;
}

.pay-result {
  margin-top: 30px;
}
</style>
