<template>
  <div class="traffic-analysis" v-loading="loading">
    <div class="toolbar">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        range-separator="至"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        value-format="YYYY-MM-DD"
        @change="loadData"
      />
    </div>

    <el-row :gutter="20">
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">PV（页面浏览量）</div>
            <div class="metric-value">{{ formatNum(overview.totalPv) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">UV（独立访客）</div>
            <div class="metric-value">{{ formatNum(overview.totalUv) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">新增用户</div>
            <div class="metric-value">{{ formatNum(overview.totalNewUsers) }}</div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card>
          <div class="metric">
            <div class="metric-label">跳出率</div>
            <div class="metric-value">{{ (overview.bounceRate || 0).toFixed(1) }}%</div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 20px;">
      <h3>流量趋势（PV/UV）</h3>
      <div ref="trafficChartRef" style="height: 350px;"></div>
    </el-card>

    <el-row :gutter="20" style="margin-top: 20px;">
      <el-col :span="12">
        <el-card>
          <h3>访问来源TOP5</h3>
          <el-table :data="sources" border stripe v-loading="channelLoading">
            <el-table-column prop="channel" label="渠道来源" />
            <el-table-column prop="pv" label="PV" width="120" />
            <el-table-column prop="uv" label="UV" width="120" />
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card>
          <h3>热门页面TOP5</h3>
          <el-table :data="hotPages" border stripe>
            <el-table-column prop="page" label="页面路径" />
            <el-table-column prop="pv" label="PV" width="120" />
          </el-table>
          <div style="padding: 10px; color: #999; font-size: 12px; text-align: center;">
            提示：热门页面数据需接入前端埋点后自动统计
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getTrafficOverview, getTrafficChannel } from '@/api/admin/analysis'

const loading = ref(false)
const channelLoading = ref(false)
const trafficChartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null

const dateRange = ref<[string, string]>(['', ''])

const overview = reactive({
  totalPv: 0,
  totalUv: 0,
  totalNewUsers: 0,
  bounceRate: 0
})

const sources = ref<any[]>([])
const hotPages = ref([
  { page: '/home', pv: 8500 },
  { page: '/products', pv: 6200 },
  { page: '/product/:id', pv: 3100 },
  { page: '/search', pv: 2800 },
  { page: '/cart', pv: 2100 }
])

const formatNum = (val: any) => {
  if (val == null) return '0'
  return Number(val).toLocaleString('zh-CN')
}

const initDateRange = () => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 30)
  const fmt = (d: Date) => {
    const pad = (n: number) => String(n).padStart(2, '0')
    return `${d.getFullYear()}-${pad(d.getMonth()+1)}-${pad(d.getDate())}`
  }
  dateRange.value = [fmt(start), fmt(end)]
}

const initChart = () => {
  if (!trafficChartRef.value) return
  if (!chartInstance) {
    chartInstance = echarts.init(trafficChartRef.value)
  }
}

const updateChart = (dailyStats: any[]) => {
  if (!chartInstance || !dailyStats || dailyStats.length === 0) return
  // dailyStats是TrafficStatistics数组，字段: date(LocalDate), pv, uv
  const dates = dailyStats.map((item: any) => {
    const d = item.date
    if (!d) return ''
    // LocalDateTime序列化后可能是数组格式[2026,6,1]或字符串
    if (Array.isArray(d)) return `${d[1]}/${d[2]}`
    return String(d).substring(5, 10) // "MM-DD"
  })
  const pvData = dailyStats.map((item: any) => item.pv || 0)
  const uvData = dailyStats.map((item: any) => item.uv || 0)

  chartInstance.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['PV', 'UV'] },
    xAxis: { type: 'category', data: dates },
    yAxis: { type: 'value' },
    series: [
      { name: 'PV', type: 'line', data: pvData, smooth: true, areaStyle: { opacity: 0.15 } },
      { name: 'UV', type: 'line', data: uvData, smooth: true, areaStyle: { opacity: 0.15 } }
    ]
  })
}

const loadData = async () => {
  loading.value = true
  try {
    const [startDate, endDate] = dateRange.value
    const [overviewRes, channelRes] = await Promise.all([
      getTrafficOverview(startDate, endDate),
      getTrafficChannel(startDate, endDate)
    ])

    const ov = (overviewRes as any)?.data || overviewRes
    Object.assign(overview, {
      totalPv: ov.totalPv || 0,
      totalUv: ov.totalUv || 0,
      totalNewUsers: ov.totalNewUsers || 0,
      bounceRate: ov.bounceRate || 0
    })

    // 更新趋势图
    await nextTick()
    initChart()
    const dailyStats = ov?.dailyStats || ov?.daily || []
    if (dailyStats.length > 0) {
      updateChart(dailyStats)
    }

    // 访问来源TOP5 - channel字段映射
    const chData = (channelRes as any)?.data || channelRes
    const channelList = Array.isArray(chData) ? chData : (chData?.records || [])
    sources.value = channelList
      .map((item: any) => ({
        channel: item.channel || item.source || '未知',
        pv: item.pv || 0,
        uv: item.uv || 0
      }))
      .sort((a: any, b: any) => b.pv - a.pv)
      .slice(0, 5)
  } catch (e) {
    console.error('加载流量数据失败:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  initDateRange()
  loadData()
})
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
.metric { text-align: center; }
.metric-label { color: #999; font-size: 14px; }
.metric-value { font-size: 28px; font-weight: bold; margin-top: 8px; }
h3 { margin-top: 0; }
</style>
