<template>
  <div class="marketing-effect" v-loading="loading">
    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="datetimerange"
        range-separator="至"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        value-format="YYYY-MM-DD HH:mm:ss"
        :default-time="[new Date(2000,1,1,0,0,0), new Date(2000,1,1,23,59,59)]"
        @change="loadData"
      />
    </div>

    <el-row :gutter="20">
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">活动总曝光</div>
            <div class="metric-value">{{ formatNum(overview.totalExposure) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">活动总点击</div>
            <div class="metric-value">{{ formatNum(overview.totalClick) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">活动总订单</div>
            <div class="metric-value">{{ formatNum(overview.totalOrders) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">活动总营收</div>
            <div class="metric-value">¥{{ formatMoney(overview.totalRevenue || overview.totalAmount) }}</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 20px;">
      <h3>各活动类型效果对比</h3>
      <div ref="effectChartRef" style="height: 350px;"></div>
    </el-card>

    <el-card style="margin-top: 20px;">
      <h3>活动效果明细（ROI排名TOP10）</h3>
      <el-table :data="roiList" border stripe>
        <el-table-column prop="activityName" label="活动名称" min-width="160" />
        <el-table-column label="活动类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ activityTypeLabel(row.activityType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="exposureCount" label="曝光量" width="100" />
        <el-table-column prop="clickCount" label="点击量" width="100" />
        <el-table-column prop="orderCount" label="订单数" width="90" />
        <el-table-column label="营收" width="120">
          <template #default="{ row }">
            ¥{{ formatMoney(row.revenue) }}
          </template>
        </el-table-column>
        <el-table-column label="ROI" width="100">
          <template #default="{ row }">
            <el-tag :type="(row.roi || 0) >= 1 ? 'success' : 'warning'" size="small">
              {{ (row.roi || 0).toFixed(2) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import * as echarts from 'echarts'
import { getMarketingOverview, getMarketingRoi } from '@/api/admin/analysis'

const loading = ref(false)
const effectChartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

const dateRange = ref<[string, string]>(['', ''])

const overview = reactive({
  totalExposure: 0,
  totalClick: 0,
  totalOrders: 0,
  totalAmount: 0,
  totalRevenue: 0
})

const roiList = ref<any[]>([])

const ACTIVITY_TYPE_MAP: Record<number, string> = {
  0: '优惠券', 1: '秒杀', 2: '拼团', 3: '分销', 4: '预售'
}
const activityTypeLabel = (t: number) => ACTIVITY_TYPE_MAP[t] || `类型${t}`

const formatNum = (val: any) => {
  if (val == null) return '0'
  return Number(val).toLocaleString('zh-CN')
}
const formatMoney = (val: any) => {
  if (val == null) return '0.00'
  return Number(val).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

const initDateRange = () => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 30)
  const fmt = (d: Date) => {
    const pad = (n: number) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
  }
  const endDate = new Date(end.getFullYear(), end.getMonth(), end.getDate(), 23, 59, 59)
  dateRange.value = [fmt(start), fmt(endDate)]
}

const initChart = () => {
  if (!effectChartRef.value) return
  if (!chartInstance) {
    chartInstance = echarts.init(effectChartRef.value)
  }
}

const updateChart = (typeData: any[]) => {
  if (!chartInstance || !typeData || typeData.length === 0) return
  // typeData是 MarketingEffect 数组，字段为 activityType(int), exposureCount, clickCount, orderCount, revenue
  const types = typeData.map((item: any) => activityTypeLabel(item.activityType))
  const exposureData = typeData.map((item: any) => item.exposureCount || 0)
  const orderData = typeData.map((item: any) => item.orderCount || 0)
  const revenueData = typeData.map((item: any) => Number(item.revenue || 0))

  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['曝光', '订单', '营收(元)'] },
    xAxis: { type: 'category', data: types },
    yAxis: [
      { type: 'value', name: '数量' },
      { type: 'value', name: '金额(元)' }
    ],
    series: [
      { name: '曝光', type: 'bar', data: exposureData },
      { name: '订单', type: 'bar', data: orderData },
      { name: '营收(元)', type: 'line', yAxisIndex: 1, data: revenueData }
    ]
  })
}

const loadData = async () => {
  loading.value = true
  try {
    const [startTime, endTime] = dateRange.value
    const [overviewRes, roiRes] = await Promise.all([
      getMarketingOverview(startTime, endTime),
      getMarketingRoi(10)
    ])

    const ov = (overviewRes as any)?.data || overviewRes
    Object.assign(overview, {
      totalExposure: ov.totalExposure || 0,
      totalClick: ov.totalClick || 0,
      totalOrders: ov.totalOrders || 0,
      totalAmount: ov.totalAmount || 0,
      totalRevenue: ov.totalRevenue || 0
    })

    const roiData = (roiRes as any)?.data || roiRes
    roiList.value = Array.isArray(roiData) ? roiData : (roiData?.records || [])

    // 图表数据: 使用effectsByType（按类型汇总的营销效果）
    const chartSource = ov?.effectsByType || roiList.value
    updateChart(chartSource)
  } catch (e) {
    console.error('加载营销数据失败:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  initDateRange()
  initChart()
  loadData()
})
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
.metric { text-align: center; }
.metric-label { color: #999; font-size: 14px; }
.metric-value { font-size: 24px; font-weight: bold; margin-top: 8px; }
h3 { margin-top: 0; }
</style>
