<template>
  <div class="admin-dashboard" v-loading="loading">
    <h2>运营数据大盘</h2>

    <!-- 核心指标 -->
    <el-row :gutter="20" class="metrics">
      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric-item">
            <div class="metric-icon" style="background: #409eff;">
              <el-icon><User /></el-icon>
            </div>
            <div class="metric-content">
              <p class="metric-label">总用户数</p>
              <p class="metric-value">{{ formatNumber(metrics.totalUsers) }}</p>
              <p class="metric-trend">今日新增: +{{ formatNumber(metrics.todayUsers) }}</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric-item">
            <div class="metric-icon" style="background: #67c23a;">
              <el-icon><ShoppingCart /></el-icon>
            </div>
            <div class="metric-content">
              <p class="metric-label">总订单数</p>
              <p class="metric-value">{{ formatNumber(metrics.totalOrders) }}</p>
              <p class="metric-trend">今日新增: +{{ formatNumber(metrics.todayOrders) }}</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric-item">
            <div class="metric-icon" style="background: #e6a23c;">
              <el-icon><Money /></el-icon>
            </div>
            <div class="metric-content">
              <p class="metric-label">总营收</p>
              <p class="metric-value">¥{{ formatMoney(metrics.totalRevenue) }}</p>
              <p class="metric-trend">今日营收: ¥{{ formatMoney(metrics.todayRevenue) }}</p>
            </div>
          </div>
        </el-card>
      </el-col>

      <el-col :span="6">
        <el-card shadow="hover">
          <div class="metric-item">
            <div class="metric-icon" style="background: #f56c6c;">
              <el-icon><Shop /></el-icon>
            </div>
            <div class="metric-content">
              <p class="metric-label">入驻商家</p>
              <p class="metric-value">{{ formatNumber(metrics.totalStores) }}</p>
              <p class="metric-trend">商品总数: {{ formatNumber(metrics.totalProducts) }}</p>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20" class="charts">
      <el-col :span="12">
        <el-card>
          <h3>近30天订单趋势</h3>
          <div ref="orderChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card>
          <h3>近30天营收趋势</h3>
          <div ref="revenueChartRef" style="height: 350px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="charts">
      <el-col :span="8">
        <el-card>
          <h3>用户增长趋势</h3>
          <div ref="userChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card>
          <h3>商品分类占比</h3>
          <div ref="categoryChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>

      <el-col :span="8">
        <el-card>
          <h3>支付方式分布</h3>
          <div ref="payChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 实时数据 -->
    <el-card class="realtime-card">
      <h3>实时数据监控</h3>
      <el-row :gutter="20">
        <el-col :span="6">
          <div class="realtime-item">
            <p class="realtime-label">当前在线人数</p>
            <p class="realtime-value">{{ realtime.onlineUsers }}</p>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="realtime-item">
            <p class="realtime-label">今日PV</p>
            <p class="realtime-value">{{ realtime.todayPv }}</p>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="realtime-item">
            <p class="realtime-label">今日UV</p>
            <p class="realtime-value">{{ realtime.todayUv }}</p>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="realtime-item">
            <p class="realtime-label">转化率</p>
            <p class="realtime-value">{{ realtime.conversionRate }}%</p>
          </div>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import * as echarts from 'echarts'
import { getDashboardData, getDashboardCharts } from '@/api/admin/dashboard'

const loading = ref(false)

const metrics = ref({
  totalUsers: 0,
  todayUsers: 0,
  totalOrders: 0,
  todayOrders: 0,
  totalRevenue: 0,
  todayRevenue: 0,
  totalStores: 0,
  totalProducts: 0
})

const realtime = ref({
  onlineUsers: 0,
  todayPv: 0,
  todayUv: 0,
  conversionRate: 0
})

// 图表数据
const chartData = ref<any>({})

const orderChartRef = ref()
const revenueChartRef = ref()
const userChartRef = ref()
const categoryChartRef = ref()
const payChartRef = ref()

// 格式化整数（千分位）
const formatNumber = (val: number) => {
  if (val == null) return '0'
  return Number(val).toLocaleString('zh-CN')
}

// 格式化金额（保留2位小数 + 千分位）
const formatMoney = (val: number) => {
  if (val == null) return '0.00'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

onMounted(() => {
  loadDashboard()
  loadCharts()
})

const loadDashboard = async () => {
  loading.value = true
  try {
    const res = await getDashboardData()
    const data = (res as any).data || res || {}
    metrics.value = {
      totalUsers: data.totalUsers || 0,
      todayUsers: data.todayNewUsers || 0,
      totalOrders: data.totalOrders || 0,
      todayOrders: data.todayOrders || 0,
      totalRevenue: data.totalRevenue || 0,
      todayRevenue: data.todayRevenue || 0,
      totalStores: data.totalStores || 0,
      totalProducts: data.totalProducts || 0
    }
  } catch (error) {
    console.error('获取仪表盘数据失败:', error)
  } finally {
    loading.value = false
  }
}

const loadCharts = async () => {
  try {
    const res = await getDashboardCharts()
    const data = (res as any).data || res || {}
    chartData.value = data
    // 实时数据
    const rt = data.realtime || {}
    realtime.value = {
      onlineUsers: rt.onlineUsers || 0,
      todayPv: rt.todayPv || 0,
      todayUv: rt.todayUv || 0,
      conversionRate: rt.conversionRate || 0
    }
    initCharts(data)
  } catch (error) {
    console.error('获取图表数据失败:', error)
    initCharts({})
  }
}

const initCharts = (data: any) => {
  // 订单趋势图
  const orderTrend = data.orderTrend || {}
  const orderChart = echarts.init(orderChartRef.value)
  orderChart.setOption({
    xAxis: { type: 'category', data: orderTrend.dates || [] },
    yAxis: { type: 'value' },
    series: [{
      name: '订单数',
      data: orderTrend.orderCounts || [],
      type: 'line',
      smooth: true,
      areaStyle: {}
    }]
  })

  // 营收趋势图
  const revenueChart = echarts.init(revenueChartRef.value)
  revenueChart.setOption({
    xAxis: { type: 'category', data: orderTrend.dates || [] },
    yAxis: { type: 'value' },
    series: [{
      name: '营收',
      data: orderTrend.revenues || [],
      type: 'line',
      smooth: true,
      areaStyle: {},
      itemStyle: { color: '#67c23a' }
    }]
  })

  // 用户增长图
  const userGrowth = data.userGrowth || {}
  const userChart = echarts.init(userChartRef.value)
  userChart.setOption({
    xAxis: { type: 'category', data: userGrowth.dates || [] },
    yAxis: { type: 'value' },
    series: [{
      name: '新增用户',
      data: userGrowth.counts || [],
      type: 'bar'
    }]
  })

  // 分类占比饼图
  const categoryChart = echarts.init(categoryChartRef.value)
  categoryChart.setOption({
    series: [{
      type: 'pie',
      radius: '60%',
      data: (data.categoryDist || []).map((c: any) => ({
        value: c.count,
        name: c.name
      }))
    }]
  })

  // 支付方式饼图
  const payChart = echarts.init(payChartRef.value)
  payChart.setOption({
    series: [{
      type: 'pie',
      radius: '60%',
      data: data.payDist || []
    }]
  })
}
</script>

<style scoped>
.admin-dashboard h2 {
  margin-bottom: 20px;
}

.metrics {
  margin-bottom: 20px;
}

.metric-item {
  display: flex;
  align-items: center;
  gap: 15px;
}

.metric-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  justify-content: center;
  align-items: center;
  color: #fff;
  font-size: 24px;
}

.metric-content {
  flex: 1;
}

.metric-label {
  color: #666;
  margin: 0;
  font-size: 14px;
}

.metric-value {
  font-size: 28px;
  font-weight: bold;
  margin: 5px 0;
}

.metric-trend {
  color: #67c23a;
  font-size: 12px;
  margin: 0;
}

.charts {
  margin-bottom: 20px;
}

.realtime-card {
  margin-top: 20px;
}

.realtime-item {
  text-align: center;
  padding: 20px;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  border-radius: 8px;
  color: #fff;
}

.realtime-label {
  margin: 0;
  font-size: 14px;
  opacity: 0.9;
}

.realtime-value {
  font-size: 32px;
  font-weight: bold;
  margin: 10px 0 0 0;
}
</style>
