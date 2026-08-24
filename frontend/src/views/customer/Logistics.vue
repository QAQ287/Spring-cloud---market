<template>
  <div class="logistics-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>物流详情</h2>
      </div>
    </el-header>

    <el-main class="main-content" v-loading="loading">
      <el-card v-if="logisticsInfo.orderSn">
        <div class="logistics-header">
          <p>订单编号：{{ logisticsInfo.orderSn }}</p>
          <p>物流公司：{{ logisticsInfo.logisticsName || logisticsInfo.logisticsCompany }}</p>
          <p>物流单号：{{ logisticsInfo.logisticsNo }}</p>
          <p>物流状态：{{ logisticsInfo.statusDesc || getStatusText(logisticsInfo.status) }}</p>
        </div>

        <el-divider />

        <el-timeline v-if="tracks.length > 0">
          <el-timeline-item
            v-for="(track, index) in tracks"
            :key="index"
            :timestamp="track.trackTime"
            :type="index === 0 ? 'primary' : ''"
          >
            <h4>{{ track.status }}</h4>
            <p>{{ track.description }}</p>
            <p v-if="track.location" class="track-location">{{ track.location }}</p>
          </el-timeline-item>
        </el-timeline>

        <el-empty v-else description="暂无物流轨迹" />
      </el-card>

      <el-empty v-else description="暂无物流信息" />
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { getLogisticsByOrder, getLogisticsTrack } from '@/api/logistics'

const route = useRoute()

const logisticsInfo = ref<any>({})
const tracks = ref<any[]>([])
const loading = ref(false)

onMounted(() => {
  loadLogistics()
})

const loadLogistics = async () => {
  const orderSn = route.query.orderSn as string
  if (!orderSn) return
  loading.value = true
  try {
    const [infoRes, trackRes] = await Promise.all([
      getLogisticsByOrder(orderSn),
      getLogisticsTrack(orderSn)
    ])
    logisticsInfo.value = infoRes.data || {}
    tracks.value = trackRes.data || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const getStatusText = (status?: number) => {
  const texts: Record<number, string> = {
    0: '待揽收',
    1: '已揽收',
    2: '运输中',
    3: '派送中',
    4: '已签收',
    5: '异常'
  }
  return texts[status || 0] || '未知'
}
</script>

<style scoped>
.logistics-container {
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

.logistics-header {
  margin-bottom: 20px;
}

.logistics-header p {
  margin: 8px 0;
}

.track-location {
  color: #999;
  font-size: 12px;
  margin-top: 5px;
}
</style>
