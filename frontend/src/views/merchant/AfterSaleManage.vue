<template>
  <div class="after-sale-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>售后处理</span>
          <div>
            <el-radio-group v-model="filterStatus" @change="loadList" size="small">
              <el-radio-button label="">全部</el-radio-button>
              <el-radio-button label="0">待审核</el-radio-button>
              <el-radio-button label="1">待退货</el-radio-button>
              <el-radio-button label="2">待收货</el-radio-button>
              <el-radio-button label="3">已完成</el-radio-button>
              <el-radio-button label="4">已拒绝</el-radio-button>
            </el-radio-group>
          </div>
        </div>
      </template>

      <el-table :data="list" border v-loading="loading">
        <el-table-column prop="orderSn" label="关联订单号" width="170" />
        <el-table-column label="商品信息" min-width="180">
          <template #default="{ row }">
            <div style="display:flex;align-items:center;gap:8px;">
              <el-image :src="row.productImage" style="width:44px;height:44px;" fit="cover" />
              <span>{{ row.productName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="type" label="售后类型" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="row.type === 1 ? 'warning' : row.type === 2 ? 'primary' : 'danger'">
              {{ row.type === 0 ? '仅退款' : row.type === 1 ? '退货退款' : '换货' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="申请原因" min-width="160" show-overflow-tooltip />
        <el-table-column prop="refundAmount" label="退款金额" width="100" align="right">
          <template #default="{ row }">¥{{ row.refundAmount }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">详情</el-button>
            <template v-if="row.status === 0">
              <el-button link type="success" size="small" @click="handleAudit(row, 1)">同意</el-button>
              <el-button link type="danger" size="small" @click="handleAudit(row, 2)">拒绝</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        @current-change="loadList"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 16px; justify-content: flex-end;"
      />
    </el-card>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="售后详情" size="500px">
      <template v-if="currentItem">
        <el-descriptions :column="2" border size="small">
          <el-descriptions-item label="订单号">{{ currentItem.orderSn }}</el-descriptions-item>
          <el-descriptions-item label="售后类型">
            <el-tag size="small" :type="currentItem.type === 1 ? 'warning' : currentItem.type === 2 ? 'primary' : 'danger'">
              {{ currentItem.type === 0 ? '仅退款' : currentItem.type === 1 ? '退货退款' : '换货' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="退款金额">¥{{ currentItem.refundAmount }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag size="small" :type="statusTag(currentItem.status)">{{ statusText(currentItem.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="申请原因" :span="2">{{ currentItem.reason }}</el-descriptions-item>
          <el-descriptions-item label="问题描述" :span="2">{{ currentItem.description || '-' }}</el-descriptions-item>
          <el-descriptions-item label="凭证图片" :span="2">
            <div style="display:flex; gap:8px; flex-wrap:wrap;">
              <el-image v-for="(img, i) in (currentItem.images || [])" :key="i" :src="img" style="width:80px;height:80px;" fit="cover" />
              <span v-if="!currentItem.images?.length">-</span>
            </div>
          </el-descriptions-item>
          <el-descriptions-item label="收货人">{{ currentItem.receiverName }}</el-descriptions-item>
          <el-descriptions-item label="联系电话">{{ currentItem.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ currentItem.createTime }}</el-descriptions-item>
          <el-descriptions-item label="处理时间">{{ currentItem.handleTime || '-' }}</el-descriptions-item>
          <el-descriptions-item v-if="currentItem.auditReason" label="处理备注" :span="2">{{ currentItem.auditReason }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>

    <!-- 审核对话框 -->
    <el-dialog v-model="auditDialogVisible" :title="auditAction === 1 ? '同意售后' : '拒绝售后'" width="450px">
      <el-form label-width="90px">
        <el-form-item label="处理备注">
          <el-input v-model="auditReason" type="textarea" :rows="3" :placeholder="auditAction === 1 ? '如：地址、退货说明等' : '请填写拒绝原因'" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditDialogVisible = false">取消</el-button>
        <el-button :type="auditAction === 1 ? 'success' : 'danger'" @click="confirmAudit">
          {{ auditAction === 1 ? '同意' : '拒绝' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const loading = ref(false)
const list = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const filterStatus = ref('')

const detailVisible = ref(false)
const currentItem = ref<any>(null)

const auditDialogVisible = ref(false)
const auditAction = ref(0)
const auditReason = ref('')
const auditId = ref(0)

onMounted(() => {
  loadList()
})

const loadList = async () => {
  loading.value = true
  try {
    const params: any = { page: currentPage.value, size: pageSize.value }
    if (filterStatus.value !== '') params.status = filterStatus.value
    const res = await request({ url: '/order/store/after-sale/list', method: 'get', params })
    list.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    // 如果没有对应接口，使用空数据
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

const statusText = (s: number) => {
  const m: Record<number, string> = { 0: '待审核', 1: '待退货', 2: '待收货', 3: '已完成', 4: '已拒绝' }
  return m[s] || '未知'
}

const statusTag = (s: number) => {
  const m: Record<number, string> = { 0: 'warning', 1: '', 2: 'primary', 3: 'success', 4: 'danger' }
  return m[s] || ''
}

const openDetail = (item: any) => {
  currentItem.value = item
  detailVisible.value = true
}

const handleAudit = (item: any, action: number) => {
  auditId.value = item.id
  auditAction.value = action
  auditReason.value = ''
  auditDialogVisible.value = true
}

const confirmAudit = async () => {
  try {
    await request({
      url: `/order/store/after-sale/audit/${auditId.value}`,
      method: 'post',
      params: { status: auditAction.value, reason: auditReason.value }
    })
    ElMessage.success(auditAction.value === 1 ? '已同意售后申请' : '已拒绝售后申请')
    auditDialogVisible.value = false
    loadList()
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '操作失败')
  }
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
