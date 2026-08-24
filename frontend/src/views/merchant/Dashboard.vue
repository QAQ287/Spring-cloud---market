<template>
  <div class="merchant-dashboard">
    <el-row :gutter="16" class="metrics-row">
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #409eff, #337ecc);">
              <el-icon size="24"><ShoppingCart /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatNum(dashboard.todayOrders) }}</div>
              <div class="metric-label">今日订单</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #67c23a, #529b2e);">
              <el-icon size="24"><Money /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">¥{{ formatNum(dashboard.todayRevenue) }}</div>
              <div class="metric-label">今日营收</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #e6a23c, #cf9236);">
              <el-icon size="24"><View /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatNum(dashboard.todayVisitors) }}</div>
              <div class="metric-label">今日访客</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #f56c6c, #d9534f);">
              <el-icon size="24"><TrendCharts /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatRate(dashboard.conversionRate) }}%</div>
              <div class="metric-label">转化率</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="metrics-row">
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #909399, #73767a);">
              <el-icon size="24"><Goods /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatNum(dashboard.totalProducts) }}</div>
              <div class="metric-label">在售商品</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #409eff, #337ecc);">
              <el-icon size="24"><List /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatNum(dashboard.totalOrders) }}</div>
              <div class="metric-label">总订单</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #67c23a, #529b2e);">
              <el-icon size="24"><Coin /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">¥{{ formatNum(dashboard.totalRevenue) }}</div>
              <div class="metric-label">总营收</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="metric-card">
          <div class="metric-inner">
            <div class="metric-icon-wrapper" style="background: linear-gradient(135deg, #e6a23c, #cf9236);">
              <el-icon size="24"><Box /></el-icon>
            </div>
            <div class="metric-text">
              <div class="metric-value">{{ formatNum(dashboard.lowStockCount) }}</div>
              <div class="metric-label">库存预警</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表 -->
    <el-row :gutter="16" class="chart-row">
      <el-col :span="16">
        <el-card>
          <template #header>
            <div class="card-title-row">
              <span>近30天销售趋势（销量 / 营收）</span>
              <el-radio-group v-model="salesChartMode" size="small" @change="renderSalesChart">
                <el-radio-button label="day">按日</el-radio-button>
                <el-radio-button label="week">按周</el-radio-button>
              </el-radio-group>
            </div>
          </template>
          <div ref="salesChartRef" style="height: 360px;"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <template #header>
            <div class="card-title-row">
              <span>商品销量排名 Top 10</span>
            </div>
          </template>
          <div class="rank-list">
            <div v-for="(item, idx) in productRank" :key="idx" class="rank-item">
              <span class="rank-num" :class="{ 'top3': idx < 3 }">{{ idx + 1 }}</span>
              <span class="rank-name">{{ item.name }}</span>
              <span class="rank-sales">{{ item.sales }}件</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="chart-row">
      <el-col :span="12">
        <el-card>
          <template #header><span>库存分布报表</span></template>
          <div ref="stockChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <template #header><span>订单状态分布</span></template>
          <div ref="orderStatusChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 待处理事项 -->
    <el-card class="todo-section">
      <template #header><span>待处理事项</span></template>
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="todo-item" style="cursor:pointer;" @click="$router.push('/merchant/order/pending-delivery')">
            <el-statistic :value="todo.pendingDelivery" title="待发货订单">
              <template #prefix><el-icon color="#e6a23c"><Warning /></el-icon></template>
            </el-statistic>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="todo-item" style="cursor:pointer;" @click="$router.push('/merchant/order/after-sale')">
            <el-statistic :value="todo.pendingAfterSale" title="待处理售后">
              <template #prefix><el-icon color="#f56c6c"><Warning /></el-icon></template>
            </el-statistic>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="todo-item" style="cursor:pointer;" @click="$router.push('/merchant/product/sku')">
            <el-statistic :value="todo.lowStockAlert" title="库存不足商品">
              <template #prefix><el-icon color="#409eff"><Warning /></el-icon></template>
            </el-statistic>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="todo-item">
            <el-statistic :value="todo.pendingReview" title="待回复评价">
              <template #prefix><el-icon color="#909399"><ChatLineSquare /></el-icon></template>
            </el-statistic>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getManageDashboard, getSalesTrend, getOrderStatusDist } from '@/api/merchant'
import request from '@/utils/request'

const salesChartRef = ref()
const stockChartRef = ref()
const orderStatusChartRef = ref()
const salesChartMode = ref('day')

const dashboard = reactive({
  todayOrders: 0,
  todayRevenue: 0,
  todayVisitors: 0,
  conversionRate: 0,
  totalProducts: 0,
  totalOrders: 0,
  totalRevenue: 0,
  lowStockCount: 0,
  soldOutCount: 0
})

const todo = reactive({
  pendingDelivery: 0,
  pendingAfterSale: 0,
  lowStockAlert: 0,
  pendingReview: 0
})

const productRank = ref<any[]>([])

const formatNum = (n: number) => {
  if (n >= 10000) return (n / 10000).toFixed(1) + 'w'
  if (n >= 1000) return (n / 1000).toFixed(1) + 'k'
  return String(n)
}

const formatRate = (n: number) => {
  return (n * 100).toFixed(2)
}

onMounted(async () => {
  await loadDashboard()
  await loadProductRank()
  await loadTodo()
  await nextTick()
  renderSalesChart()
  renderStockChart()
  renderOrderStatusChart()
})

const loadDashboard = async () => {
  try {
    const res = await getManageDashboard()
    const d = res.data || {}
    dashboard.todayOrders = d.todayOrders || 0
    dashboard.todayRevenue = d.todayRevenue || 0
    dashboard.totalOrders = d.totalOrders || 0
    dashboard.totalRevenue = d.totalRevenue || 0
    dashboard.totalProducts = d.totalProducts || 0
    // 对接真实访客数和转化率（后端基于今日下单独立用户数计算）
    dashboard.todayVisitors = d.todayVisitors || 0
    dashboard.conversionRate = d.conversionRate || 0
    dashboard.lowStockCount = d.lowStockCount || 0
    dashboard.soldOutCount = d.soldOutCount || 0
  } catch (e) {
    console.error('数据加载失败', e)
  }
}

const loadProductRank = async () => {
  try {
    const res = await request({ url: '/product/stats/sales', method: 'get' })
    productRank.value = res.data || []
  } catch (e) {
    // API不可用时展示空状态，不再使用硬编码数据
    productRank.value = []
    console.error('商品排名加载失败', e)
  }
}

const loadTodo = async () => {
  try {
    const [orderRes, afterSaleRes] = await Promise.all([
      request({ url: '/order/store/list', method: 'get', params: { status: 1, size: 1 } }),
      request({ url: '/order/store/after-sale/list', method: 'get', params: { status: 0, size: 1 } }).catch(() => ({ data: { total: 0 } }))
    ])
    todo.pendingDelivery = orderRes.data?.total || 0
    todo.pendingAfterSale = afterSaleRes.data?.total || 0
    todo.lowStockAlert = dashboard.lowStockCount
  } catch (e) {
    // ignore
  }
}

const renderSalesChart = async () => {
  if (!salesChartRef.value) return
  const chart = echarts.init(salesChartRef.value)

  // 对接真实API：近30天每日销量与营收
  let dates: string[] = []
  let salesData: number[] = []
  let revenueData: number[] = []
  try {
    const res = await getSalesTrend(30)
    const d = res.data || {}
    dates = d.dates || []
    salesData = (d.orderCounts || []).map((v: any) => Number(v) || 0)
    revenueData = (d.revenues || []).map((v: any) => Number(v) || 0)
  } catch (e) {
    console.error('销量趋势加载失败', e)
  }

  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['销量', '营收'] },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: dates, axisLabel: { rotate: 45, fontSize: 10 } },
    yAxis: [
      { type: 'value', name: '件' },
      { type: 'value', name: '元' }
    ],
    series: [
      { name: '销量', type: 'bar', data: salesData, itemStyle: { borderRadius: [4,4,0,0], color: '#409eff' } },
      { name: '营收', type: 'line', yAxisIndex: 1, data: revenueData, smooth: true, itemStyle: { color: '#67c23a' }, areaStyle: { color: 'rgba(103,194,58,0.1)' } }
    ]
  })
}

const renderStockChart = () => {
  if (!stockChartRef.value) return
  const chart = echarts.init(stockChartRef.value)
  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: {},
    series: [{
      type: 'pie',
      radius: ['45%', '70%'],
      label: { show: true },
      data: [
        { value: Math.max(0, dashboard.totalProducts - dashboard.lowStockCount - dashboard.soldOutCount), name: '库存正常' },
        { value: dashboard.lowStockCount, name: '库存不足' },
        { value: dashboard.soldOutCount, name: '已售罄' }
      ]
    }]
  })
}

const renderOrderStatusChart = async () => {
  if (!orderStatusChartRef.value) return
  const chart = echarts.init(orderStatusChartRef.value)

  // 对接真实API：订单状态分布
  // status: 0待支付 1待发货 2待收货 3已完成 4已取消 5售后中
  const statusNameMap: Record<number, string> = {
    0: '待支付', 1: '待发货', 2: '待收货', 3: '已完成', 4: '已取消', 5: '售后中'
  }
  let pieData: { value: number; name: string }[] = []
  try {
    const res = await getOrderStatusDist()
    const list = res.data || []
    pieData = list.map((item: any) => ({
      value: Number(item.count) || 0,
      name: statusNameMap[Number(item.status)] || `状态${item.status}`
    })).filter((d: any) => d.value > 0)
  } catch (e) {
    console.error('订单状态分布加载失败', e)
  }

  chart.setOption({
    tooltip: { trigger: 'item' },
    legend: { orient: 'horizontal', bottom: 0 },
    series: [{
      type: 'pie',
      radius: '65%',
      center: ['50%', '45%'],
      label: { formatter: '{b}: {c}' },
      data: pieData
    }]
  })
}
</script>

<style scoped>
.metrics-row {
  margin-bottom: 16px;
}

.metric-card {
  cursor: default;
}

.metric-inner {
  display: flex;
  align-items: center;
  gap: 14px;
}

.metric-icon-wrapper {
  width: 52px;
  height: 52px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  flex-shrink: 0;
}

.metric-text {
  flex: 1;
  min-width: 0;
}

.metric-value {
  font-size: 22px;
  font-weight: 700;
  color: #303133;
  line-height: 1.2;
}

.metric-label {
  font-size: 13px;
  color: #909399;
  margin-top: 2px;
}

.chart-row {
  margin-bottom: 16px;
}

.card-title-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.rank-list {
  max-height: 360px;
  overflow-y: auto;
}

.rank-item {
  display: flex;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
  font-size: 13px;
}

.rank-item:last-child {
  border-bottom: none;
}

.rank-num {
  width: 24px;
  height: 24px;
  line-height: 24px;
  text-align: center;
  border-radius: 4px;
  background: #f0f2f5;
  color: #909399;
  margin-right: 10px;
  font-weight: 600;
  font-size: 12px;
}

.rank-num.top3 {
  background: linear-gradient(135deg, #f56c6c, #e6a23c);
  color: #fff;
}

.rank-name {
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.rank-sales {
  color: #909399;
  margin-left: 10px;
}

.todo-section {
  margin-top: 16px;
}
</style>
