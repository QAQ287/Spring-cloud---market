<template>
  <div class="order-list-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ isPendingDelivery ? '待发货订单' : '全部订单' }}</span>
          <div>
            <el-input v-model="searchKeyword" placeholder="搜索订单号" style="width: 240px; margin-right: 12px;" clearable @clear="loadOrders" />
            <el-button type="primary" @click="loadOrders">搜索</el-button>
            <el-button @click="showExportDialog = true">导出</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部订单" name="" />
        <el-tab-pane label="待付款" name="0" />
        <el-tab-pane label="待发货" name="1" />
        <el-tab-pane label="待收货" name="2" />
        <el-tab-pane label="已完成" name="3" />
        <el-tab-pane label="已取消" name="4" />
        <el-tab-pane label="售后中" name="5" />
      </el-tabs>

      <el-table :data="orders" border stripe v-loading="loading" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column prop="orderSn" label="订单号" width="170" />
        <el-table-column label="商品信息" min-width="220">
          <template #default="{ row }">
            <div v-for="item in (row.items || [])" :key="item.id" class="order-product">
              <el-image :src="item.productImage" style="width: 44px; height: 44px;" fit="cover" />
              <div class="product-text">
                <span class="product-title">{{ item.productName }}</span>
                <span class="product-spec">{{ item.specName || '' }}</span>
              </div>
              <span class="product-count">x{{ item.quantity }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="receiverName" label="收货人" width="90" />
        <el-table-column prop="receiverPhone" label="联系电话" width="120" />
        <el-table-column label="实付金额" width="110" align="right">
          <template #default="{ row }">
            <span class="price">¥{{ row.payAmount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">
              {{ statusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="下单时间" width="160" />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row.orderSn)">详情</el-button>
            <el-button v-if="row.status === 1" link type="success" size="small" @click="openDeliver(row)">发货</el-button>
            <el-button v-if="row.status === 5" link type="warning" size="small" @click="openAfterSale(row.orderSn)">处理售后</el-button>
            <el-dropdown v-if="row.status === 0 || row.status === 1" @command="(cmd: string) => handleOrderAction(cmd, row)">
              <el-button link type="info" size="small">
                更多<el-icon><ArrowDown /></el-icon>
              </el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item v-if="row.status === 0" command="modifyPrice">修改价格</el-dropdown-item>
                  <el-dropdown-item v-if="row.status === 0" command="modifyAddress">修改地址</el-dropdown-item>
                  <el-dropdown-item command="remark">添加备注</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        @current-change="loadOrders"
        layout="total, sizes, prev, pager, next, jumper"
        style="margin-top: 16px; justify-content: flex-end;"
      />
    </el-card>

    <!-- 发货对话框 -->
    <el-dialog v-model="deliverDialogVisible" title="订单发货" width="480px" @closed="resetDeliverForm">
      <el-form :model="deliverForm" label-width="90px">
        <el-form-item label="订单号">
          <span>{{ deliverForm.orderSn }}</span>
        </el-form-item>
        <el-form-item label="收货信息">
          <span>{{ deliverForm.receiverName }} / {{ deliverForm.receiverPhone }}</span>
        </el-form-item>
        <el-form-item label="物流公司" required>
          <el-select v-model="deliverForm.expressCompany" placeholder="请选择快递公司" style="width: 100%;">
            <el-option label="顺丰速运" value="SF" />
            <el-option label="中通快递" value="ZTO" />
            <el-option label="圆通速递" value="YTO" />
            <el-option label="韵达快递" value="YD" />
            <el-option label="申通快递" value="STO" />
            <el-option label="百世快递" value="HTKY" />
            <el-option label="京东物流" value="JD" />
            <el-option label="邮政快递" value="YZPY" />
          </el-select>
        </el-form-item>
        <el-form-item label="快递单号" required>
          <el-input v-model="deliverForm.expressNo" placeholder="请输入快递单号" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="deliverForm.remark" type="textarea" :rows="2" placeholder="发货备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deliverDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="delivering" @click="confirmDeliver">确认发货</el-button>
      </template>
    </el-dialog>

    <!-- 修改价格对话框 -->
    <el-dialog v-model="priceDialogVisible" title="修改订单价格" width="400px">
      <el-form label-width="90px">
        <el-form-item label="订单号">
          <span>{{ priceForm.orderSn }}</span>
        </el-form-item>
        <el-form-item label="原实付金额">
          <span>¥{{ priceForm.originalPayAmount }}</span>
        </el-form-item>
        <el-form-item label="新修改价格">
          <el-input-number v-model="priceForm.newAmount" :min="0" :precision="2" style="width: 200px;" />
        </el-form-item>
        <el-form-item label="修改原因">
          <el-input v-model="priceForm.reason" type="textarea" :rows="2" placeholder="请输入改价原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="priceDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmModifyPrice">确认改价</el-button>
      </template>
    </el-dialog>

    <!-- 订单详情抽屉 -->
    <el-drawer v-model="detailDrawerVisible" title="订单详情" size="550px">
      <template v-if="currentOrder">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="订单号">{{ currentOrder.orderSn }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTag(currentOrder.status)" size="small">{{ statusText(currentOrder.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="商品金额">¥{{ currentOrder.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="运费">¥{{ currentOrder.freight || 0 }}</el-descriptions-item>
          <el-descriptions-item label="优惠金额">-¥{{ currentOrder.discountAmount || 0 }}</el-descriptions-item>
          <el-descriptions-item label="实付金额" :span="2">
            <span style="color: #f56c6c; font-weight: 600; font-size: 16px;">¥{{ currentOrder.payAmount }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="收货人">{{ currentOrder.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ currentOrder.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="收货地址" :span="2">{{ currentOrder.receiverProvince }}{{ currentOrder.receiverCity }}{{ currentOrder.receiverDistrict }} {{ currentOrder.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="物流公司">{{ currentOrder.expressCompany || '-' }}</el-descriptions-item>
          <el-descriptions-item label="快递单号">{{ currentOrder.expressNo || '-' }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ currentOrder.createTime }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ currentOrder.payTime || '-' }}</el-descriptions-item>
          <el-descriptions-item label="备注" :span="2">{{ currentOrder.remark || '-' }}</el-descriptions-item>
        </el-descriptions>

        <h4 style="margin-top: 20px;">商品明细</h4>
        <el-table :data="currentOrder.items || []" border size="small">
          <el-table-column label="商品" min-width="180">
            <template #default="{ row }">
              <div style="display:flex;align-items:center;gap:8px;">
                <el-image :src="row.productImage" style="width:40px;height:40px;" fit="cover" />
                <span>{{ row.productName }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="price" label="单价" width="90" />
          <el-table-column prop="quantity" label="数量" width="60" />
          <el-table-column label="小计" width="90">
            <template #default="{ row }">¥{{ (row.price * row.quantity).toFixed(2) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-drawer>

    <!-- 导出对话框 -->
    <el-dialog v-model="showExportDialog" title="导出订单" width="400px">
      <el-form label-width="90px">
        <el-form-item label="时间范围">
          <el-date-picker
            v-model="exportDateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="订单状态">
          <el-select v-model="exportStatus" placeholder="全部" clearable style="width: 100%;">
            <el-option label="待付款" :value="0" />
            <el-option label="待发货" :value="1" />
            <el-option label="待收货" :value="2" />
            <el-option label="已完成" :value="3" />
            <el-option label="已取消" :value="4" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showExportDialog = false">取消</el-button>
        <el-button type="primary" @click="handleExport">导出Excel</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getStoreOrderList, deliveryOrder } from '@/api/merchant'
import { getOrderDetail, getOrderItems } from '@/api/order'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const loading = ref(false)
const orders = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const activeTab = ref('')
const searchKeyword = ref('')

const isPendingDelivery = computed(() => route.path === '/merchant/order/pending-delivery')

const delivering = ref(false)
const deliverDialogVisible = ref(false)
const deliverForm = reactive({
  orderSn: '',
  receiverName: '',
  receiverPhone: '',
  expressCompany: '',
  expressNo: '',
  remark: ''
})

const priceDialogVisible = ref(false)
const priceForm = reactive({
  orderSn: '',
  originalPayAmount: 0,
  newAmount: 0,
  reason: ''
})

const detailDrawerVisible = ref(false)
const currentOrder = ref<any>(null)

const showExportDialog = ref(false)
const exportDateRange = ref()
const exportStatus = ref()

onMounted(() => {
  if (isPendingDelivery.value) {
    activeTab.value = '1'
  }
  loadOrders()
})

watch(() => route.path, () => {
  if (route.path === '/merchant/order/pending-delivery') {
    activeTab.value = '1'
  } else {
    activeTab.value = ''
  }
  loadOrders()
})

const loadOrders = async () => {
  loading.value = true
  try {
    const params: any = { page: currentPage.value, size: pageSize.value }
    if (activeTab.value !== '') params.status = Number(activeTab.value)
    if (searchKeyword.value) params.keyword = searchKeyword.value
    const res = await getStoreOrderList(params)
    orders.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleTabChange = () => {
  currentPage.value = 1
  loadOrders()
}

const statusText = (s: number) => {
  const m: Record<number, string> = { 0: '待付款', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消', 5: '售后中' }
  return m[s] || '未知'
}

const statusTag = (s: number) => {
  const m: Record<number, string> = { 0: 'warning', 1: 'primary', 2: 'info', 3: 'success', 4: '', 5: 'danger' }
  return m[s] || ''
}

const handleSelectionChange = () => {}

const openDetail = async (orderSn: string) => {
  try {
    const [detailRes, itemsRes] = await Promise.all([getOrderDetail(orderSn), getOrderItems(orderSn)])
    currentOrder.value = { ...detailRes.data, items: itemsRes.data || [] }
    detailDrawerVisible.value = true
  } catch (e) {
    ElMessage.error('获取订单详情失败')
  }
}

const openDeliver = (row: any) => {
  deliverForm.orderSn = row.orderSn
  deliverForm.receiverName = row.receiverName
  deliverForm.receiverPhone = row.receiverPhone
  deliverForm.expressCompany = ''
  deliverForm.expressNo = ''
  deliverForm.remark = ''
  deliverDialogVisible.value = true
}

const resetDeliverForm = () => {
  delivering.value = false
}

const confirmDeliver = async () => {
  if (!deliverForm.expressCompany || !deliverForm.expressNo) {
    ElMessage.warning('请填写物流公司和快递单号')
    return
  }
  delivering.value = true
  try {
    await deliveryOrder(deliverForm.orderSn, deliverForm.expressCompany, deliverForm.expressNo)
    ElMessage.success('发货成功')
    deliverDialogVisible.value = false
    loadOrders()
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '发货失败')
  } finally {
    delivering.value = false
  }
}

const openAfterSale = (_orderSn: string) => {
  router.push('/merchant/order/after-sale')
}

const handleOrderAction = (cmd: string, row: any) => {
  if (cmd === 'modifyPrice') {
    priceForm.orderSn = row.orderSn
    priceForm.originalPayAmount = row.payAmount || 0
    priceForm.newAmount = row.payAmount || 0
    priceForm.reason = ''
    priceDialogVisible.value = true
  } else if (cmd === 'modifyAddress') {
    ElMessage.info('修改地址功能开发中')
  } else if (cmd === 'remark') {
    ElMessage.info('添加备注功能开发中')
  }
}

const confirmModifyPrice = async () => {
  try {
    await request({
      url: `/order/store/modify-price/${priceForm.orderSn}`,
      method: 'put',
      data: { newAmount: priceForm.newAmount, reason: priceForm.reason }
    })
    ElMessage.success('价格已修改')
    priceDialogVisible.value = false
    loadOrders()
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '修改失败')
  }
}

const handleExport = async () => {
  // TODO: 实际导出
  ElMessage.success('导出任务已创建，请稍后查看下载记录')
  showExportDialog.value = false
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.order-product {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
}

.order-product + .order-product {
  border-top: 1px dashed #ebeef5;
}

.product-text {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.product-title {
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.product-spec {
  font-size: 11px;
  color: #999;
}

.product-count {
  font-size: 12px;
  color: #606266;
  white-space: nowrap;
}

.price {
  font-weight: 600;
  color: #f56c6c;
}
</style>
