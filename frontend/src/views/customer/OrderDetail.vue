<template>
  <div class="order-detail-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>订单详情</h2>
      </div>
    </el-header>

    <el-main class="main-content" v-loading="loading">
      <el-card v-if="order.orderSn">
        <div class="order-status">
          <h3>订单状态：{{ getStatusText(order.status) }}</h3>
          <p>订单编号：{{ order.orderSn }}</p>
          <p>下单时间：{{ order.createTime }}</p>
        </div>

        <el-divider />

        <div class="section">
          <h4>收货信息</h4>
          <p>{{ order.receiverName }} {{ order.receiverPhone }}</p>
          <p>{{ order.receiverProvince }}{{ order.receiverCity }}{{ order.receiverDistrict }}{{ order.receiverDetailAddress }}</p>
        </div>

        <el-divider />

        <div class="section">
          <h4>商品信息</h4>
          <div v-for="item in orderItems" :key="item.id" class="order-item">
            <img :src="item.productImage" class="item-image" />
            <div class="item-info">
              <h4>{{ item.productName }}</h4>
              <p>{{ item.skuSpec }}</p>
            </div>
            <div class="item-price">¥{{ item.price }}</div>
            <div class="item-quantity">x{{ item.quantity }}</div>
          </div>
        </div>

        <el-divider />

        <div class="section">
          <h4>订单金额</h4>
          <div class="amount-row">
            <span>商品总额</span>
            <span>¥{{ order.totalAmount }}</span>
          </div>
          <div class="amount-row">
            <span>运费</span>
            <span>¥{{ order.freightAmount || 0 }}</span>
          </div>
          <div class="amount-row">
            <span>优惠</span>
            <span>-¥{{ order.discountAmount || 0 }}</span>
          </div>
          <div class="amount-row" v-if="order.couponAmount > 0">
            <span>优惠券抵扣</span>
            <span>-¥{{ order.couponAmount }}</span>
          </div>
          <div class="amount-row" v-if="order.redPacketAmount > 0">
            <span>红包抵扣</span>
            <span>-¥{{ order.redPacketAmount }}</span>
          </div>
          <div class="amount-row" v-if="order.fullReductionAmount > 0">
            <span>满减优惠</span>
            <span>-¥{{ order.fullReductionAmount }}</span>
          </div>
          <div class="amount-row total">
            <span>实付金额</span>
            <span class="total-amount">¥{{ order.payAmount }}</span>
          </div>
        </div>

        <el-divider />

        <div class="section" v-if="order.expressCompany">
          <h4>物流信息</h4>
          <p>快递公司：{{ order.expressCompany }}</p>
          <p>快递单号：{{ order.expressNo }}</p>
          <el-button type="primary" link @click="viewLogistics">查看物流</el-button>
        </div>

        <div class="actions">
          <el-button v-if="order.status === 0" type="primary" @click="handlePay">去支付</el-button>
          <el-button v-if="order.status === 0" @click="handleCancel">取消订单</el-button>
          <el-button v-if="order.status === 2" type="success" @click="handleConfirm">确认收货</el-button>
          <el-button v-if="order.status === 3" type="warning" @click="handleAfterSale">申请售后</el-button>
          <el-button v-if="order.status === 3" type="primary" @click="handleEvaluate">评价</el-button>
        </div>
      </el-card>

      <el-empty v-else description="订单不存在" />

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
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOrderDetail, getOrderItems, cancelOrder, confirmReceive } from '@/api/order'
import { submitEvaluation } from '@/api/product'

const route = useRoute()
const router = useRouter()

const order = ref<any>({})
const orderItems = ref<any[]>([])
const loading = ref(false)
const evaluateDialogVisible = ref(false)
const evaluateOrderItems = ref<any[]>([])
const evaluateLoading = ref(false)

onMounted(() => {
  loadOrderDetail()
})

const loadOrderDetail = async () => {
  const orderSn = route.params.orderSn as string
  if (!orderSn) return
  loading.value = true
  try {
    const [detailRes, itemsRes] = await Promise.all([
      getOrderDetail(orderSn),
      getOrderItems(orderSn)
    ])
    order.value = detailRes.data || {}
    orderItems.value = itemsRes.data || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const getStatusText = (status: number) => {
  const texts: Record<number, string> = {
    0: '待付款',
    1: '待发货',
    2: '待收货',
    3: '已完成',
    4: '已取消',
    5: '售后中'
  }
  return texts[status] || '未知'
}

const handlePay = () => {
  router.push({
    path: '/payment',
    query: {
      orderSn: order.value.orderSn,
      amount: order.value.payAmount,
      payType: order.value.payType || 0
    }
  })
}

const handleCancel = async () => {
  try {
    await ElMessageBox.confirm('确定要取消订单吗？', '提示', { type: 'warning' })
    await cancelOrder(order.value.orderSn, '用户主动取消')
    ElMessage.success('订单已取消')
    loadOrderDetail()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const handleConfirm = async () => {
  try {
    await ElMessageBox.confirm('确认已收到货物？', '提示', { type: 'success' })
    await confirmReceive(order.value.orderSn)
    ElMessage.success('确认收货成功')
    loadOrderDetail()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const handleAfterSale = () => {
  router.push({
    path: '/after-sale/apply',
    query: { orderSn: order.value.orderSn }
  })
}

const viewLogistics = () => {
  router.push({
    path: '/logistics',
    query: { orderSn: order.value.orderSn }
  })
}

const handleEvaluate = () => {
  evaluateOrderItems.value = (orderItems.value || []).map((item: any) => ({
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
        orderId: order.value.orderSn,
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
.order-detail-container {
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
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px;
}

.order-status {
  text-align: center;
  padding: 20px 0;
}

.order-status h3 {
  color: #ff4d4f;
  margin-bottom: 10px;
}

.section {
  margin: 20px 0;
}

.section h4 {
  margin-bottom: 15px;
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

.amount-row {
  display: flex;
  justify-content: space-between;
  margin: 10px 0;
}

.amount-row.total {
  font-size: 18px;
  font-weight: bold;
  margin-top: 20px;
}

.total-amount {
  color: #ff4d4f;
  font-size: 24px;
}

.actions {
  display: flex;
  justify-content: center;
  gap: 15px;
  margin-top: 30px;
}

.evaluate-item {
  margin-bottom: 20px;
  padding-bottom: 20px;
  border-bottom: 1px solid #eee;
}

.evaluate-product {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.evaluate-image {
  width: 50px;
  height: 50px;
  object-fit: cover;
  border-radius: 4px;
}

.evaluate-sku {
  color: #999;
  font-size: 12px;
}

.evaluate-rating {
  margin-bottom: 10px;
}
</style>
