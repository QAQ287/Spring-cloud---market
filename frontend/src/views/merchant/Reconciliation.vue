<template>
  <div class="reconciliation">
    <el-card>
      <div class="toolbar">
        <el-date-picker v-model="dateRange" type="daterange" range-separator="至"
          start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" @change="loadData" />
        <el-select v-model="settleStatus" placeholder="结算状态" clearable style="width: 140px; margin-left: 12px;" @change="loadData">
          <el-option label="待结算" value="pending" />
          <el-option label="已结算" value="settled" />
        </el-select>
        <el-button type="primary" @click="handleExport" style="margin-left: 12px;">导出对账单</el-button>
      </div>

      <!-- 汇总卡片 -->
      <el-row :gutter="16" style="margin-bottom: 16px;">
        <el-col :span="6">
          <el-statistic title="总应收金额" :value="summary.totalAmount" prefix="¥" :value-style="{ color: '#409eff' }" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="平台佣金" :value="summary.totalCommission" prefix="¥" :value-style="{ color: '#e6a23c' }" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="支付手续费" :value="summary.totalFee" prefix="¥" :value-style="{ color: '#f56c6c' }" />
        </el-col>
        <el-col :span="6">
          <el-statistic title="实际结算" :value="summary.totalSettlement" prefix="¥" :value-style="{ color: '#67c23a' }" />
        </el-col>
      </el-row>

      <el-table :data="records" border stripe v-loading="loading">
        <el-table-column prop="settleSn" label="结算单号" width="180" />
        <el-table-column prop="period" label="结算周期" width="200" />
        <el-table-column label="订单数" width="80" prop="orderCount" />
        <el-table-column label="应收金额" width="120">
          <template #default="{ row }">¥{{ (row.totalAmount || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="平台佣金" width="110">
          <template #default="{ row }">¥{{ (row.commission || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="手续费" width="100">
          <template #default="{ row }">¥{{ (row.fee || 0).toFixed(2) }}</template>
        </el-table-column>
        <el-table-column label="实结金额" width="120">
          <template #default="{ row }">
            <span style="font-weight:600;color:#67c23a;">¥{{ (row.settlementAmount || 0).toFixed(2) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'settled' ? 'success' : 'warning'" size="small">
              {{ row.status === 'settled' ? '已结算' : '待结算' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="settleTime" label="结算时间" width="160" />
        <el-table-column label="操作" width="120">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">查看明细</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="page" v-model:page-size="size" :total="total"
          :page-sizes="[10,20,50]" layout="total,sizes,prev,pager,next"
          @current-change="loadData" @size-change="loadData"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const dateRange = ref<[string, string]>(['', ''])
const settleStatus = ref('')
const records = ref<any[]>([])
const total = ref(0)
const page = ref(1)
const size = ref(10)

const summary = reactive({
  totalAmount: 0, totalCommission: 0, totalFee: 0, totalSettlement: 0
})

onMounted(() => {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - 30)
  const fmt = (d: Date) => d.toISOString().split('T')[0]
  dateRange.value = [fmt(start), fmt(end)]
  loadData()
})

const loadData = async () => {
  loading.value = true
  try {
    const [s, e] = dateRange.value
    const params: any = { page: page.value, size: size.value }
    if (s) params.startDate = s
    if (e) params.endDate = e
    if (settleStatus.value) params.status = settleStatus.value
    const res = await request({ url: '/order/store/reconciliation', method: 'get', params })
    const d = (res as any)?.data || res
    records.value = d?.records || []
    total.value = d?.total || 0
    // 汇总
    summary.totalAmount = d?.summary?.totalAmount || records.value.reduce((s: number, r: any) => s + (r.totalAmount || 0), 0)
    summary.totalCommission = d?.summary?.totalCommission || records.value.reduce((s: number, r: any) => s + (r.commission || 0), 0)
    summary.totalFee = d?.summary?.totalFee || records.value.reduce((s: number, r: any) => s + (r.fee || 0), 0)
    summary.totalSettlement = d?.summary?.totalSettlement || records.value.reduce((s: number, r: any) => s + (r.settlementAmount || 0), 0)
  } catch (e) { console.error(e) }
  finally { loading.value = false }
}

const openDetail = (row: any) => {
  ElMessage.info(`结算单 ${row.settleSn} 明细，功能开发中`)
}

const handleExport = () => {
  ElMessage.info('对账单导出功能开发中，敬请期待')
}
</script>

<style scoped>
.toolbar { margin-bottom: 16px; display: flex; align-items: center; }
.pagination { margin-top: 16px; display: flex; justify-content: flex-end; }
</style>
