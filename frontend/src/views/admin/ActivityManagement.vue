<template>
  <div class="activity-management">
    <el-card>
      <div class="toolbar">
        <el-input v-model="searchKeyword" placeholder="搜索活动名称/类型" style="width: 260px; margin-right: 12px;" clearable @keyup.enter="handleSearch" />
        <el-select v-model="filterType" placeholder="活动类型" clearable style="width: 140px; margin-right: 12px;">
          <el-option label="优惠券" value="coupon" />
          <el-option label="秒杀" value="seckill" />
          <el-option label="拼团" value="group_buy" />
          <el-option label="预售" value="presale" />
          <el-option label="满减" value="full_reduction" />
          <el-option label="套餐" value="combo" />
          <el-option label="分销" value="distribution" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="success" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增活动
        </el-button>
      </div>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部" name="all" />
        <el-tab-pane label="进行中" name="running" />
        <el-tab-pane label="待开始" name="pending" />
        <el-tab-pane label="已结束" name="ended" />
      </el-tabs>

      <el-table :data="activities" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="活动名称" min-width="180" show-overflow-tooltip />
        <el-table-column label="活动类型" width="110">
          <template #default="{ row }">
            <el-tag size="small">{{ activityTypeLabel(row.activityType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column prop="endTime" label="结束时间" width="170" />
        <el-table-column prop="description" label="描述" min-width="150" show-overflow-tooltip />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleViewDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'running'"
              link type="danger"
              @click="handleEndActivity(row)"
            >结束</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.page"
          v-model:page-size="pagination.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next"
          @current-change="loadActivities"
          @size-change="loadActivities"
        />
      </div>
    </el-card>

    <!-- 新增活动对话框 -->
    <el-dialog v-model="showDialog" title="新增活动" width="600px">
      <el-form :model="createForm" label-width="110px">
        <el-form-item label="活动名称" required>
          <el-input v-model="createForm.name" placeholder="请输入活动名称" />
        </el-form-item>
        <el-form-item label="活动类型" required>
          <el-select v-model="createForm.type" placeholder="请选择活动类型" style="width: 100%;" @change="onTypeChange">
            <el-option label="优惠券" value="coupon" />
            <el-option label="秒杀" value="seckill" />
            <el-option label="拼团" value="group_buy" />
            <el-option label="预售" value="presale" />
            <el-option label="满减" value="full_reduction" />
            <el-option label="套餐" value="combo" />
            <el-option label="分销" value="distribution" />
          </el-select>
        </el-form-item>
        <el-form-item label="活动描述">
          <el-input v-model="createForm.description" type="textarea" :rows="3" placeholder="请输入活动描述" />
        </el-form-item>
        <template v-if="createForm.type === 'coupon'">
          <el-form-item label="优惠金额(元)">
            <el-input-number v-model="createForm.couponAmount" :min="0" :precision="2" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="使用门槛(元)">
            <el-input-number v-model="createForm.minAmount" :min="0" :precision="2" style="width: 100%;" placeholder="满多少可用" />
          </el-form-item>
        </template>
        <template v-if="createForm.type === 'seckill'">
          <el-form-item label="秒杀价格(元)">
            <el-input-number v-model="createForm.seckillPrice" :min="0" :precision="2" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="秒杀库存">
            <el-input-number v-model="createForm.stock" :min="1" style="width: 100%;" />
          </el-form-item>
        </template>
        <el-form-item label="活动时间" required>
          <el-date-picker
            v-model="createForm.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%;"
          />
        </el-form-item>
      </el-form>
      <el-alert type="info" :closable="false" show-icon style="margin-top: 8px;">
        提示：创建活动将由运营后台直接下发到营销服务，即时生效。
      </el-alert>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">创建活动</el-button>
      </template>
    </el-dialog>

    <!-- 活动详情对话框 -->
    <el-dialog v-model="showDetail" title="活动详情" width="550px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="活动ID">{{ detail.id }}</el-descriptions-item>
        <el-descriptions-item label="活动名称">{{ detail.name }}</el-descriptions-item>
        <el-descriptions-item label="活动类型">{{ activityTypeLabel(detail.activityType) }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag size="small" :type="statusTagType(detail.status)">{{ statusLabel(detail.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="开始时间">{{ detail.startTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ detail.endTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ detail.description || '暂无描述' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getActivityList, createActivity, updateActivityStatus, type ActivityVO } from '@/api/admin/activity'

// 活动类型中文映射
const ACTIVITY_TYPE_MAP: Record<string, string> = {
  coupon: '优惠券', seckill: '秒杀', group_buy: '拼团',
  presale: '预售', full_reduction: '满减', combo: '套餐', distribution: '分销'
}

const STATUS_TAG_TYPE: Record<string, string> = {
  running: 'success', pending: 'warning', ended: 'info', draft: 'info'
}

const STATUS_LABEL: Record<string, string> = {
  running: '进行中', pending: '待开始', ended: '已结束', draft: '草稿'
}

const activityTypeLabel = (type?: string) => ACTIVITY_TYPE_MAP[type || ''] || type || '-'
const statusTagType = (status?: string) => STATUS_TAG_TYPE[status || ''] || 'info'
const statusLabel = (status?: string) => STATUS_LABEL[status || ''] || status || '-'

const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const filterType = ref('')
const activeTab = ref('all')
const activities = ref<ActivityVO[]>([])
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const showDetail = ref(false)
const detail = reactive<Partial<ActivityVO>>({})

const createForm = reactive({
  name: '',
  type: '',
  description: '',
  couponAmount: null as number | null,
  minAmount: null as number | null,
  seckillPrice: null as number | null,
  stock: null as number | null,
  timeRange: [] as string[]
})

onMounted(() => { loadActivities() })

const loadActivities = async () => {
  loading.value = true
  try {
    const status = activeTab.value === 'all' ? undefined : activeTab.value
    const res = await getActivityList({
      page: pagination.page,
      size: pagination.size,
      keyword: searchKeyword.value || undefined,
      type: filterType.value || undefined,
      status
    })
    const data = (res as any)?.data
    if (data?.records) {
      activities.value = data.records
      total.value = data.total || 0
    } else if (Array.isArray(data)) {
      activities.value = data
      total.value = data.length
    }
  } catch (e) {
    console.error('加载活动列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.page = 1; loadActivities() }
const handleTabChange = () => { pagination.page = 1; loadActivities() }

const onTypeChange = () => {
  createForm.couponAmount = null
  createForm.minAmount = null
  createForm.seckillPrice = null
  createForm.stock = null
}

const handleAdd = () => {
  Object.assign(createForm, {
    name: '', type: '', description: '',
    couponAmount: null, minAmount: null, seckillPrice: null, stock: null,
    timeRange: []
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!createForm.name || !createForm.type) {
    ElMessage.warning('请填写活动名称和类型')
    return
  }
  if (!createForm.timeRange || createForm.timeRange.length !== 2) {
    ElMessage.warning('请选择活动时间范围')
    return
  }
  submitting.value = true
  try {
    const params: any = {
      activityType: createForm.type,
      name: createForm.name,
      description: createForm.description,
      startTime: createForm.timeRange[0],
      endTime: createForm.timeRange[1]
    }
    if (createForm.type === 'coupon') {
      if (createForm.couponAmount != null) params.amount = createForm.couponAmount
      if (createForm.minAmount != null) params.minAmount = createForm.minAmount
    }
    if (createForm.type === 'seckill') {
      if (createForm.seckillPrice != null) params.price = createForm.seckillPrice
      if (createForm.stock != null) params.stock = createForm.stock
    }
    await createActivity(params)
    ElMessage.success('活动创建成功')
    showDialog.value = false
    loadActivities()
  } catch (e) {
    console.error('创建活动失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleViewDetail = (row: ActivityVO) => {
  Object.assign(detail, row)
  showDetail.value = true
}

const handleEndActivity = async (row: ActivityVO) => {
  try {
    await ElMessageBox.confirm(
      `确定要结束活动「${row.name}」吗？结束后将不可恢复。`,
      '结束活动确认',
      { type: 'warning', confirmButtonText: '确认结束' }
    )
    await updateActivityStatus(row.id!, row.activityType, 'ended')
    ElMessage.success('活动已结束')
    loadActivities()
  } catch (e) {
    if (e !== 'cancel') console.error('结束活动失败:', e)
  }
}
</script>

<style scoped>
.toolbar { margin-bottom: 16px; display: flex; align-items: center; flex-wrap: wrap; gap: 4px; }
.pagination { margin-top: 15px; display: flex; justify-content: flex-end; }
</style>
