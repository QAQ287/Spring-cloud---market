<template>
  <div class="order-list-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>我的订单</h2>
      </div>
    </el-header>

    <el-main class="main-content">
      <!-- 订单状态筛选 -->
      <el-tabs v-model="activeTab" @tab-change="loadOrders">
        <el-tab-pane label="全部" name="all" />
        <el-tab-pane label="待付款" name="0" />
        <el-tab-pane label="待发货" name="1" />
        <el-tab-pane label="待收货" name="2" />
        <el-tab-pane label="已完成" name="3" />
        <el-tab-pane label="已取消" name="4" />
      </el-tabs>

      <!-- 订单列表 -->
      <el-card v-for="order in orders" :key="order.orderSn" class="order-card">
        <div class="order-header">
          <span>订单号: {{ order.orderSn }}</span>
          <span>下单时间: {{ order.createTime }}</span>
          <el-tag :type="getStatusType(order.status)">{{ getStatusText(order.status) }}</el-tag>
        </div>

        <div v-for="item in order.items" :key="item.id" class="order-item">
          <img :src="item.productImage" class="item-image" />
          <div class="item-info">
            <h4>{{ item.productName }}</h4>
            <p>{{ item.skuSpec }}</p>
          </div>
          <div class="item-price">¥{{ item.price }}</div>
          <div class="item-quantity">x{{ item.quantity }}</div>
        </div>

        <div class="order-footer">
          <div class="order-total">
            <span>共 {{ order.items?.length || 0 }} 件商品</span>
            <span class="total-amount">实付: ¥{{ order.payAmount }}</span>
          </div>
          <div class="order-actions">
            <el-button v-if="order.status === 0" type="primary" @click="handlePay(order)">去支付</el-button>
            <el-button v-if="order.status === 0" @click="handleCancel(order.orderSn)">取消订单</el-button>
            <el-button v-if="order.status === 2" type="success" @click="handleConfirm(order.orderSn)">确认收货</el-button>
            <el-button @click="viewDetail(order.orderSn)">查看详情</el-button>
            <el-button v-if="order.status === 3" type="warning" @click="handleAfterSale(order.orderSn)">申请售后</el-button>
            <el-button v-if="order.status === 3" type="primary" @click="handleEvaluate(order)">评价</el-button>
          </div>
        </div>
      </el-card>

      <!-- 评价弹窗 -->
      <el-dialog v-model="evaluateDialogVisible" title="评价商品" width="600px">
        <div v-for="item in evaluateOrderItems" :key="item.id" class="evaluate-item">
          <div class="evaluate-product">
            <img :src="item.productImage" class="evaluate-image" />
            <div>
              <p>{{ item.productName }}</p>
              <p class="evaluate-sku">{{ item.skuSpec }}</p>
            </div>
          </div>
          <div class="evaluate-rating">
            <span>评分：</span>
            <el-rate v-model="item.rating" />
          </div>
          <el-input
            v-model="item.content"
            type="textarea"
            :rows="3"
            placeholder="请输入评价内容"
            maxlength="500"
            show-word-limit
          />
        </div>
        <template #footer>
          <el-button @click="evaluateDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="submitEvaluate" :loading="evaluateLoading">提交评价</el-button>
        </template>
      </el-dialog>

      <!-- 分页 -->
      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        @current-change="loadOrders"
        layout="total, prev, pager, next"
        style="margin-top: 20px; justify-content: center;"
      />
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderList, cancelOrder, confirmReceive } from '@/api/order'
import { submitEvaluation } from '@/api/product'

const router = useRouter()
const route = useRoute()

const activeTab = ref('all')
const orders = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const evaluateDialogVisible = ref(false)
const evaluateOrderItems = ref<any[]>([])
const evaluateOrderSn = ref('')
const evaluateLoading = ref(false)

const loadOrders = async () => {
  try {
    const params: any = { page: currentPage.value, size: pageSize.value }
    if (activeTab.value !== 'all') {
      params.status = Number(activeTab.value)
    }
    
    const res = await getOrderList(params)
    orders.value = res.data.records
    total.value = res.data.total
  } catch (error) {
    console.error(error)
  }
}

watch(() => route.query.status, () => {
  const status = route.query.status
  activeTab.value = status === undefined || status === null || status === '' ? 'all' : String(status)
  currentPage.value = 1
  loadOrders()
}, { immediate: true })

const getStatusType = (status: number) => {
  const types: Record<number, string> = {
    0: 'warning',
    1: 'primary',
    2: 'success',
    3: '',
    4: 'info'
  }
  return types[status] || ''
}

const getStatusText = (status: number) => {
  const texts: Record<number, string> = {
    0: '待付款',
    1: '待发货',
    2: '待收货',
    3: '已完成',
    4: '已取消'
  }
  return texts[status] || '未知'
}

const handlePay = (order: any) => {
  router.push({
    path: '/payment',
    query: {
      orderSn: order.orderSn,
      amount: order.payAmount,
      payType: order.payType || 0
    }
  })
}

const handleCancel = async (orderSn: string) => {
  try {
    await ElMessageBox.confirm('确定要取消订单吗？', '提示', { type: 'warning' })
    await cancelOrder(orderSn, '用户主动取消')
    ElMessage.success('订单已取消')
    loadOrders()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const handleConfirm = async (orderSn: string) => {
  try {
    await ElMessageBox.confirm('确认已收到货物？', '提示', { type: 'success' })
    await confirmReceive(orderSn)
    ElMessage.success('确认收货成功')
    loadOrders()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const viewDetail = (orderSn: string) => {
  router.push(`/order/${orderSn}`)
}

const handleAfterSale = (orderSn: string) => {
  router.push(`/after-sale/apply?orderSn=${orderSn}`)
}

const handleEvaluate = (order: any) => {
  evaluateOrderSn.value = order.orderSn
  evaluateOrderItems.value = (order.items || []).map((item: any) => ({
    ...item,
    rating: 5,
    content: ''
  }))
  evaluateDialogVisible.value = true
}

const submitEvaluate = async () => {
  const invalid = evaluateOrderItems.value.some(item => !item.rating || !item.content.trim())
  if (invalid) {
    ElMessage.warning('请为每件商品评分并填写评价内容')
    return
  }
  evaluateLoading.value = true
  try {
    for (const item of evaluateOrderItems.value) {
      await submitEvaluation({
        productId: item.spuId || item.productId,
        skuId: item.skuId,
        orderSn: evaluateOrderSn.value,
        rating: item.rating,
        content: item.content.trim(),
        images: '[]'
      })
    }
    ElMessage.success('评价提交成功')
    evaluateDialogVisible.value = false
  } catch (error) {
    console.error(error)
  } finally {
    evaluateLoading.value = false
  }
}
</script>

<style scoped>
.order-list-container {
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

.order-card {
  margin-bottom: 20px;
}

.order-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 15px;
  border-bottom: 1px solid #eee;
  color: #666;
}

.order-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px 0;
  border-bottom: 1px solid #f5f5f5;
}

.item-image {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
}

.item-info {
  flex: 1;
}

.item-price {
  color: #ff4d4f;
  font-weight: bold;
}

.order-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 15px;
  margin-top: 15px;
  border-top: 2px solid #eee;
}

.order-total {
  display: flex;
  gap: 20px;
}

.total-amount {
  color: #ff4d4f;
  font-size: 20px;
  font-weight: bold;
}

.order-actions {
  display: flex;
  gap: 10px;
}

.evaluate-item {
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.evaluate-product {
  display: flex;
  gap: 15px;
  margin-bottom: 10px;
}

.evaluate-image {
  width: 60px;
  height: 60px;
  object-fit: cover;
  border-radius: 4px;
}

.evaluate-sku {
  color: #999;
  font-size: 12px;
}

.evaluate-rating {
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}
</style>
