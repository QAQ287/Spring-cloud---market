<template>
  <div class="redpacket-container">
    <h3>红包中心</h3>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="可领取" name="available">
        <el-row :gutter="20" v-if="availableRedPackets.length > 0">
          <el-col :xs="24" :sm="12" :md="8" v-for="rp in availableRedPackets" :key="rp.id">
            <el-card class="redpacket-card">
              <div class="rp-amount">¥{{ rp.amount }}</div>
              <h4>{{ rp.name }}</h4>
              <p class="rp-condition" v-if="rp.minAmount > 0">满 ¥{{ rp.minAmount }} 可用</p>
              <p class="rp-condition" v-else>无门槛使用</p>
              <p class="rp-time">有效期：{{ formatTime(rp.startTime) }} 至 {{ formatTime(rp.endTime) }}</p>
              <p class="rp-stock">剩余 {{ rp.totalCount - rp.receivedCount }} / {{ rp.totalCount }} 个</p>
              <el-button type="danger" @click="receive(rp.id)" :loading="receivingId === rp.id">
                立即领取
              </el-button>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-else description="暂无可领取的红包" />
      </el-tab-pane>

      <el-tab-pane label="我的红包" name="mine">
        <el-row :gutter="20" v-if="userRedPackets.length > 0">
          <el-col :xs="24" :sm="12" :md="8" v-for="rp in userRedPackets" :key="rp.id">
            <el-card class="redpacket-card" :class="{ used: rp.status === 1, expired: rp.status === 2 }">
              <div class="rp-amount">¥{{ rp.amount }}</div>
              <h4>{{ rp.name }}</h4>
              <p class="rp-condition" v-if="rp.minAmount > 0">满 ¥{{ rp.minAmount }} 可用</p>
              <p class="rp-condition" v-else>无门槛使用</p>
              <p class="rp-time">有效期至 {{ formatTime(rp.endTime) }}</p>
              <p class="rp-status">{{ getStatusText(rp.status) }}</p>
            </el-card>
          </el-col>
        </el-row>
        <el-empty v-else description="暂无红包" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAvailableRedPackets, receiveRedPacket, getUserRedPackets } from '@/api/redpacket'

const activeTab = ref('available')
const availableRedPackets = ref<any[]>([])
const userRedPackets = ref<any[]>([])
const receivingId = ref<number | null>(null)

onMounted(() => {
  loadAvailableRedPackets()
  loadUserRedPackets()
})

const loadAvailableRedPackets = async () => {
  try {
    const res = await getAvailableRedPackets()
    availableRedPackets.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

const loadUserRedPackets = async () => {
  try {
    const [userRes, rpRes] = await Promise.all([
      getUserRedPackets(),
      getAvailableRedPackets()
    ])
    const records = (userRes.data || []) as any[]
    const rpList = (rpRes.data || []) as any[]

    userRedPackets.value = records.map((record: any) => {
      const rpInfo = rpList.find((r: any) => r.id === record.redPacketId)
      return {
        ...record,
        amount: record.amount ?? rpInfo?.amount ?? 0,
        name: record.name || rpInfo?.name || '红包',
        minAmount: record.minAmount ?? rpInfo?.minAmount ?? 0,
        endTime: record.endTime || rpInfo?.endTime || record.useTime
      }
    })
  } catch (error) {
    console.error(error)
  }
}

const receive = async (redPacketId: number) => {
  receivingId.value = redPacketId
  try {
    await receiveRedPacket(redPacketId)
    ElMessage.success('红包领取成功')
    loadAvailableRedPackets()
    loadUserRedPackets()
  } catch (error) {
    console.error(error)
  } finally {
    receivingId.value = null
  }
}

const getStatusText = (status?: number) => {
  const texts: Record<number, string> = {
    0: '未使用',
    1: '已使用',
    2: '已过期'
  }
  return texts[status || 0] || '未知'
}

const formatTime = (time?: string) => {
  if (!time) return ''
  return time.replace('T', ' ').substring(0, 16)
}
</script>

<style scoped>
.redpacket-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.redpacket-container h3 {
  margin-bottom: 20px;
}

.redpacket-card {
  margin-bottom: 20px;
  text-align: center;
}

.rp-amount {
  font-size: 32px;
  color: #ff4d4f;
  font-weight: bold;
  margin-bottom: 10px;
}

.rp-condition {
  color: #666;
  font-size: 14px;
}

.rp-time {
  color: #999;
  font-size: 12px;
  margin: 8px 0;
}

.rp-stock {
  color: #999;
  font-size: 12px;
  margin-bottom: 10px;
}

.rp-status {
  color: #409eff;
  margin-top: 10px;
}

.redpacket-card.used .rp-amount,
.redpacket-card.used .rp-status {
  color: #999;
}

.redpacket-card.expired .rp-amount,
.redpacket-card.expired .rp-status {
  color: #ccc;
}
</style>
