<template>
  <div class="after-sale-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>申请售后</h2>
      </div>
    </el-header>

    <el-main class="main-content">
      <el-card v-loading="loading">
        <el-form :model="form" label-width="120px">
          <el-form-item label="订单编号">
            <el-input v-model="form.orderSn" disabled />
          </el-form-item>
          <el-form-item label="售后类型">
            <el-radio-group v-model="form.type">
              <el-radio :value="0">退款</el-radio>
              <el-radio :value="1">退货退款</el-radio>
              <el-radio :value="2">换货</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item v-if="form.type !== 2" label="退款金额">
            <el-input-number v-model="form.refundAmount" :min="0.01" :precision="2" />
          </el-form-item>
          <el-form-item label="售后原因">
            <el-select v-model="form.reason" placeholder="请选择售后原因" style="width: 100%;">
              <el-option label="商品质量问题" value="商品质量问题" />
              <el-option label="商品与描述不符" value="商品与描述不符" />
              <el-option label="发错货" value="发错货" />
              <el-option label="少件/漏发" value="少件/漏发" />
              <el-option label="其他" value="其他" />
            </el-select>
          </el-form-item>
          <el-form-item label="问题描述">
            <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请详细描述您的问题" />
          </el-form-item>
        </el-form>

        <div class="actions">
          <el-button @click="$router.back()">取消</el-button>
          <el-button type="primary" @click="submitAfterSale" :loading="submitting">提交申请</el-button>
        </div>
      </el-card>
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { applyAfterSale } from '@/api/after-sale'
import { getOrderDetail } from '@/api/order'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const submitting = ref(false)

const form = reactive({
  orderSn: '',
  type: 0,
  refundAmount: 0,
  reason: '',
  description: ''
})

onMounted(() => {
  const orderSn = route.query.orderSn as string
  if (orderSn) {
    form.orderSn = orderSn
    loadOrder(orderSn)
  }
})

const loadOrder = async (orderSn: string) => {
  loading.value = true
  try {
    const res = await getOrderDetail(orderSn)
    const order = res.data || {}
    form.refundAmount = Number(order.payAmount) || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const submitAfterSale = async () => {
  if (!form.reason) {
    ElMessage.warning('请选择售后原因')
    return
  }
  if (form.type !== 2 && (!form.refundAmount || form.refundAmount <= 0)) {
    ElMessage.warning('请输入退款金额')
    return
  }
  submitting.value = true
  try {
    await applyAfterSale({
      orderSn: form.orderSn,
      type: form.type,
      refundAmount: form.type === 2 ? undefined : form.refundAmount,
      reason: form.reason,
      description: form.description,
      status: 0
    })
    ElMessage.success('售后申请已提交')
    router.push('/orders')
  } catch (error) {
    console.error(error)
  } finally {
    submitting.value = false
  }
}
</script>

<style scoped>
.after-sale-container {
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

.actions {
  display: flex;
  justify-content: center;
  gap: 20px;
  margin-top: 30px;
}
</style>
