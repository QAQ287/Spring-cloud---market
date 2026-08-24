<template>
  <div class="points-container">
    <h3>积分等级</h3>

    <!-- 积分概览卡片 -->
    <el-card class="points-card">
      <el-row :gutter="20" align="middle">
        <el-col :span="6">
          <div class="points-display">
            <span class="points-label">当前积分</span>
            <span class="points-value">{{ pointsInfo.points || 0 }}</span>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="level-display">
            <span class="level-label">当前等级</span>
            <el-tag type="warning" size="large">{{ pointsInfo.level?.levelName || '普通会员' }}</el-tag>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="discount-display">
            <span class="discount-label">等级折扣</span>
            <span class="discount-value">{{ (pointsInfo.level?.discount || 1) * 10 }}折</span>
          </div>
        </el-col>
        <el-col :span="6" style="text-align: right">
          <el-button
            type="primary"
            @click="handleSignIn"
            :loading="signing"
            :disabled="hasSignedToday"
          >
            {{ hasSignedToday ? '今日已签到' : '每日签到' }}
          </el-button>
          <p class="sign-tip" v-if="hasSignedToday">明天再来领积分吧~</p>
        </el-col>
      </el-row>

      <!-- 等级进度条 -->
      <div class="level-progress" v-if="nextLevel">
        <div class="progress-header">
          <span>距离【{{ nextLevel.levelName }}】还需 <strong>{{ pointsToNext }}</strong> 积分</span>
        </div>
        <el-progress
          :percentage="levelProgress"
          :stroke-width="12"
          :show-text="false"
          status="warning"
        />
        <div class="progress-labels">
          <span>{{ currentLevel?.levelName || '青铜会员' }}</span>
          <span>{{ nextLevel.levelName }}</span>
        </div>
      </div>
    </el-card>

    <!-- 如何获取积分 -->
    <el-card class="section-card">
      <template #header>
        <span>如何获取积分</span>
      </template>
      <el-row :gutter="20">
        <el-col :span="6" v-for="way in earnWays" :key="way.title">
          <div class="earn-way">
            <el-icon :size="32" :color="way.color">
              <component :is="way.icon" />
            </el-icon>
            <h4>{{ way.title }}</h4>
            <p>{{ way.desc }}</p>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <!-- 我的权益 -->
    <el-card class="section-card">
      <template #header>
        <span>我的权益</span>
      </template>
      <el-row :gutter="20" v-if="myBenefits.length > 0">
        <el-col :span="8" v-for="benefit in myBenefits" :key="benefit.id">
          <el-card class="benefit-card" shadow="hover">
            <div class="benefit-icon">
              <el-icon :size="24" color="#e6a23c">
                <component :is="getBenefitIcon(benefit.benefitType)" />
              </el-icon>
            </div>
            <h4>{{ benefit.benefitName }}</h4>
            <p>{{ benefit.description }}</p>
          </el-card>
        </el-col>
      </el-row>
      <el-empty v-else description="暂无权益" :image-size="60" />
    </el-card>

    <!-- 等级说明 -->
    <el-card class="section-card">
      <template #header>
        <span>会员等级说明</span>
      </template>
      <el-timeline>
        <el-timeline-item
          v-for="level in levels"
          :key="level.id"
          :type="level.level === currentLevelNumber ? 'primary' : 'info'"
          :hollow="level.level !== currentLevelNumber"
        >
          <div class="level-item" :class="{ active: level.level === currentLevelNumber }">
            <h4>{{ level.levelName }}</h4>
            <p class="level-range">{{ level.minPoints }} - {{ level.maxPoints }} 积分</p>
            <p class="level-discount">享受 {{ level.discount * 10 }} 折优惠</p>
            <p class="level-privileges">{{ level.privileges }}</p>
          </div>
        </el-timeline-item>
      </el-timeline>
    </el-card>

    <!-- 积分记录 -->
    <el-card class="section-card">
      <template #header>
        <div class="section-header">
          <span>积分记录</span>
          <el-select v-model="logType" placeholder="全部类型" clearable size="small" style="width: 120px">
            <el-option label="全部" value="" />
            <el-option label="签到" :value="0" />
            <el-option label="购物" :value="1" />
            <el-option label="活动" :value="2" />
            <el-option label="退款" :value="3" />
          </el-select>
        </div>
      </template>
      <el-table :data="pointsLog" style="width: 100%" v-loading="logLoading">
        <el-table-column prop="createTime" label="时间" width="180" />
        <el-table-column prop="points" label="变动" width="100">
          <template #default="{ row }">
            <span :style="{ color: row.points > 0 ? '#67c23a' : '#ff4d4f', fontWeight: 'bold' }">
              {{ row.points > 0 ? '+' : '' }}{{ row.points }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="getTypeTagType(row.type)" size="small">
              {{ getTypeName(row.type) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="说明" />
      </el-table>
      <el-pagination
        v-if="logTotal > logPageSize"
        class="pagination"
        background
        layout="prev, pager, next"
        :total="logTotal"
        :page-size="logPageSize"
        :current-page="logPage"
        @current-change="handleLogPageChange"
      />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, watch, markRaw } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, ShoppingCart, Present, Refresh, Coin, Discount } from '@element-plus/icons-vue'
import { getPointsInfo, signIn, getPointsLog, getAllLevels } from '@/api/points'
import { getMyBenefits } from '@/api/member'

const pointsInfo = ref<any>({})
const pointsLog = ref<any[]>([])
const levels = ref<any[]>([])
const myBenefits = ref<any[]>([])
const signing = ref(false)
const logLoading = ref(false)
const hasSignedToday = ref(false)

// 积分记录分页
const logPage = ref(1)
const logPageSize = ref(10)
const logTotal = ref(0)
const logType = ref<number | ''>('')

// 获取积分方式
const earnWays = [
  { title: '每日签到', desc: '每日签到得5积分', icon: markRaw(Calendar), color: '#409eff' },
  { title: '购物消费', desc: '消费1元得1积分', icon: markRaw(ShoppingCart), color: '#67c23a' },
  { title: '参与活动', desc: '参与活动赢积分', icon: markRaw(Present), color: '#e6a23c' },
  { title: '评价晒单', desc: '评价得10积分', icon: markRaw(Refresh), color: '#f56c6c' }
]

// 当前等级
const currentLevel = computed(() => pointsInfo.value.level)
const currentLevelNumber = computed(() => currentLevel.value?.level || 1)

// 下一等级
const nextLevel = computed(() => {
  const current = currentLevelNumber.value
  return levels.value.find(l => l.level === current + 1)
})

// 距离下一等级所需积分
const pointsToNext = computed(() => {
  if (!nextLevel.value) return 0
  return nextLevel.value.minPoints - (pointsInfo.value.points || 0)
})

// 等级进度百分比
const levelProgress = computed(() => {
  if (!currentLevel.value || !nextLevel.value) return 100
  const current = pointsInfo.value.points || 0
  const min = currentLevel.value.minPoints || 0
  const max = nextLevel.value.minPoints
  return Math.min(100, Math.max(0, ((current - min) / (max - min)) * 100))
})

onMounted(() => {
  loadPointsInfo()
  loadPointsLog()
  loadLevels()
  loadMyBenefits()
})

watch(logType, () => {
  logPage.value = 1
  loadPointsLog()
})

const loadMyBenefits = async () => {
  try {
    const res = await getMyBenefits()
    myBenefits.value = (res.data?.benefits || []) as any[]
  } catch (error) {
    console.error(error)
  }
}

const loadPointsInfo = async () => {
  try {
    const res = await getPointsInfo()
    pointsInfo.value = res.data || {}
    // 检查今日是否已签到（假设接口返回 hasSignedToday 字段）
    hasSignedToday.value = res.data?.hasSignedToday || false
  } catch (error) {
    console.error(error)
  }
}

const loadPointsLog = async () => {
  logLoading.value = true
  try {
    const res = await getPointsLog()
    let logs = res.data?.records || []
    // 前端筛选类型
    if (logType.value !== '') {
      logs = logs.filter((log: any) => log.type === logType.value)
    }
    pointsLog.value = logs
    logTotal.value = logs.length
  } catch (error) {
    console.error(error)
  } finally {
    logLoading.value = false
  }
}

const loadLevels = async () => {
  try {
    const res = await getAllLevels()
    levels.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

const handleSignIn = async () => {
  signing.value = true
  try {
    const res = await signIn()
    ElMessage.success(`签到成功，获得 ${res.data} 积分`)
    hasSignedToday.value = true
    loadPointsInfo()
    loadPointsLog()
  } catch (error) {
    console.error(error)
  } finally {
    signing.value = false
  }
}

const handleLogPageChange = (page: number) => {
  logPage.value = page
  loadPointsLog()
}

const getTypeName = (type: number) => {
  const names: Record<number, string> = { 0: '签到', 1: '购物', 2: '活动', 3: '退款' }
  return names[type] || '其他'
}

const getTypeTagType = (type: number) => {
  const types: Record<number, string> = { 0: 'success', 1: 'primary', 2: 'warning', 3: 'info' }
  return types[type] || 'info'
}

const getBenefitIcon = (type: string) => {
  const icons: Record<string, any> = {
    discount: markRaw(Discount),
    points: markRaw(Coin),
    gift: markRaw(Present)
  }
  return icons[type] || markRaw(Present)
}
</script>

<style scoped>
.points-container {
  background: #fff;
  padding: 20px;
  border-radius: 4px;
  min-height: 400px;
}

.points-container h3 {
  margin-bottom: 20px;
}

.points-card {
  margin-bottom: 20px;
}

.points-display, .level-display, .discount-display {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.points-label, .level-label, .discount-label {
  color: #909399;
  font-size: 14px;
}

.points-value {
  font-size: 32px;
  font-weight: bold;
  color: #ff4d4f;
}

.discount-value {
  font-size: 24px;
  font-weight: bold;
  color: #e6a23c;
}

.sign-tip {
  font-size: 12px;
  color: #909399;
  margin: 5px 0 0;
}

.level-progress {
  margin-top: 20px;
  padding-top: 20px;
  border-top: 1px solid #ebeef5;
}

.progress-header {
  margin-bottom: 10px;
  font-size: 14px;
  color: #606266;
}

.progress-header strong {
  color: #e6a23c;
  font-size: 16px;
}

.progress-labels {
  display: flex;
  justify-content: space-between;
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

.section-card {
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.earn-way {
  text-align: center;
  padding: 15px;
}

.earn-way h4 {
  margin: 10px 0 5px;
}

.earn-way p {
  color: #909399;
  font-size: 13px;
  margin: 0;
}

.benefit-card {
  text-align: center;
  margin-bottom: 20px;
}

.benefit-icon {
  margin-bottom: 10px;
}

.benefit-card h4 {
  margin: 0 0 5px;
}

.benefit-card p {
  color: #909399;
  font-size: 13px;
  margin: 0;
}

.level-item {
  padding: 5px 0;
}

.level-item.active {
  color: #409eff;
}

.level-item h4 {
  margin: 0 0 5px;
}

.level-range {
  color: #909399;
  font-size: 13px;
  margin: 3px 0;
}

.level-discount {
  color: #e6a23c;
  font-size: 13px;
  margin: 3px 0;
}

.level-privileges {
  color: #606266;
  font-size: 13px;
  margin: 3px 0;
}

.pagination {
  margin-top: 15px;
  justify-content: center;
}
</style>
