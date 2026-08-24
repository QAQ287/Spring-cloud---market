<template>
  <div class="user-portrait" v-loading="loading">
    <el-row :gutter="20">
      <el-col :span="8">
        <el-card>
          <h3>性别分布</h3>
          <div ref="genderChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <h3>年龄分布</h3>
          <div ref="ageChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
      <el-col :span="8">
        <el-card>
          <h3>消费层级</h3>
          <div ref="consumeChartRef" style="height: 300px;"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card style="margin-top: 20px;">
      <h3>用户地区TOP10</h3>
      <el-table :data="regionTop10" border stripe>
        <el-table-column prop="region" label="地区" />
        <el-table-column prop="count" label="用户数" width="120" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { getUserProfileOverview } from '@/api/admin/analysis'

const loading = ref(false)
const genderChartRef = ref<HTMLElement>()
const ageChartRef = ref<HTMLElement>()
const consumeChartRef = ref<HTMLElement>()

let genderChartInstance: echarts.ECharts | null = null
let ageChartInstance: echarts.ECharts | null = null
let consumeChartInstance: echarts.ECharts | null = null

const regionTop10 = ref<any[]>([])

// 性别标签映射
const GENDER_LABELS: Record<number, string> = { 0: '未知', 1: '男', 2: '女' }
// 年龄组标签映射
const AGE_LABELS: Record<number, string> = { 1: '18岁以下', 2: '18-25岁', 3: '25-35岁', 4: '35-45岁', 5: '45-55岁', 6: '55岁以上' }
// 等级标签
const LEVEL_LABELS: Record<number, string> = { 1: '普通会员', 2: '银卡会员', 3: '金卡会员', 4: '钻石会员', 5: '至尊会员' }

const initCharts = () => {
  if (genderChartRef.value && !genderChartInstance) {
    genderChartInstance = echarts.init(genderChartRef.value)
  }
  if (ageChartRef.value && !ageChartInstance) {
    ageChartInstance = echarts.init(ageChartRef.value)
  }
  if (consumeChartRef.value && !consumeChartInstance) {
    consumeChartInstance = echarts.init(consumeChartRef.value)
  }
}

// 将后端Map数据转为图表数据
const mapDistribution = (items: any[], labelMap: Record<number, string>) => {
  return (items || []).map((item: any) => ({
    name: labelMap[item.gender ?? item.age_group ?? item.level] || item.region || item.channel || '未知',
    value: item.count || 0
  }))
}

const updateCharts = (data: any) => {
  // 性别分布
  if (genderChartInstance && data.genderDistribution) {
    genderChartInstance.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
      series: [{
        type: 'pie',
        radius: '60%',
        data: mapDistribution(data.genderDistribution, GENDER_LABELS),
        label: { formatter: '{b}\n{d}%' }
      }]
    })
  }

  // 年龄分布
  if (ageChartInstance && data.ageDistribution) {
    ageChartInstance.setOption({
      tooltip: { trigger: 'axis' },
      xAxis: {
        type: 'category',
        data: mapDistribution(data.ageDistribution, AGE_LABELS).map(d => d.name),
        axisLabel: { rotate: 20 }
      },
      yAxis: { type: 'value', name: '人数' },
      series: [{
        type: 'bar',
        data: mapDistribution(data.ageDistribution, AGE_LABELS).map(d => d.value),
        itemStyle: { color: '#409eff' }
      }]
    })
  }

  // 消费层级
  if (consumeChartInstance && data.levelDistribution) {
    consumeChartInstance.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c}人 ({d}%)' },
      series: [{
        type: 'pie',
        radius: ['40%', '70%'],
        data: mapDistribution(data.levelDistribution, LEVEL_LABELS),
        label: { formatter: '{b}\n{d}%' }
      }]
    })
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getUserProfileOverview()
    const data = (res as any)?.data || res

    // 初始化图表后更新
    await nextTick()
    initCharts()
    updateCharts(data)

    // 地区TOP10 - 后端返回 [{region: "广东", count: 123}, ...]
    regionTop10.value = (data.regionTop10 || []).map((item: any) => ({
      region: item.region || item.name || '未知',
      count: item.count || 0
    }))
  } catch (e) {
    console.error('加载用户画像数据失败:', e)
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
h3 { margin-top: 0; }
</style>
