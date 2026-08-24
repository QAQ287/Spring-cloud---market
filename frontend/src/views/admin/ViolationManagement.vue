<template>
  <div class="violation-management">
    <el-card>
      <!-- 商家/用户Tab切换 -->
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="商家违规" name="store" />
        <el-tab-pane label="用户违规" name="user" />
      </el-tabs>

      <div class="toolbar">
        <el-input v-model="searchKeyword" placeholder="搜索违规描述/对象" style="width: 240px; margin-right: 12px;" clearable @keyup.enter="handleSearch" />
        <el-select v-model="filterType" placeholder="违规类型" clearable style="width: 150px; margin-right: 12px;">
          <el-option label="售假" value="fake" />
          <el-option label="刷单" value="spam" />
          <el-option label="投诉" value="complain" />
          <el-option label="逾期" value="overdue" />
          <el-option label="辱骂" value="abuse" />
          <el-option label="欺诈" value="fraud" />
          <el-option label="其他" value="other" />
        </el-select>
        <el-select v-model="filterStatus" placeholder="状态" clearable style="width: 130px; margin-right: 12px;">
          <el-option label="待处理" :value="0" />
          <el-option label="已处理" :value="1" />
          <el-option label="申诉中" :value="2" />
          <el-option label="已撤销" :value="3" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="danger" @click="handleCreate">
          <el-icon><Plus /></el-icon> 创建违规
        </el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column prop="id" label="编号" width="80" />
        <el-table-column label="处罚对象" min-width="150">
          <template #default="{ row }">
            <span v-if="activeTab === 'store'">{{ row.storeId ? '店铺#' + row.storeId : '-' }}</span>
            <span v-else>{{ row.username || '用户#' + row.userId }}</span>
          </template>
        </el-table-column>
        <el-table-column label="对象类型" width="100">
          <template #default>
            <el-tag :type="activeTab === 'store' ? 'warning' : 'info'">
              {{ activeTab === 'store' ? '店铺' : '用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="违规类型" width="100">
          <template #default="{ row }">
            <el-tag type="danger">{{ violationTypeLabel(row.violationType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="description" label="违规原因" min-width="200" show-overflow-tooltip />
        <el-table-column label="严重程度" width="100">
          <template #default="{ row }">
            <el-rate v-model="row.severity" disabled :max="5" size="small" />
          </template>
        </el-table-column>
        <el-table-column label="处罚措施" width="140">
          <template #default="{ row }">
            <el-tag :type="penaltyTagType(row)">
              {{ penaltyLabel(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handler" label="处理人" width="100" />
        <el-table-column prop="handleTime" label="处理时间" width="170" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleView(row)">详情</el-button>
            <el-button v-if="row.status === 0" link type="danger" @click="handlePunish(row)">执行处罚</el-button>
            <el-button v-if="row.status === 1" link type="warning" @click="handleRevoke(row)">撤销处罚</el-button>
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
          @current-change="loadData"
          @size-change="loadData"
        />
      </div>
    </el-card>

    <!-- 详情对话框 -->
    <el-dialog v-model="showDetail" title="违规详情" width="600px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="处罚对象">
          {{ activeTab === 'store' ? '店铺#' + detail.storeId : (detail.username || '用户#' + detail.userId) }}
        </el-descriptions-item>
        <el-descriptions-item label="违规类型">{{ violationTypeLabel(detail.violationType) }}</el-descriptions-item>
        <el-descriptions-item label="违规原因">{{ detail.description }}</el-descriptions-item>
        <el-descriptions-item label="证据">{{ detail.evidence || '无' }}</el-descriptions-item>
        <el-descriptions-item label="严重程度">{{ detail.severity }} / 5</el-descriptions-item>
        <el-descriptions-item label="处罚措施">{{ penaltyLabel(detail) }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusLabel(detail.status) }}</el-descriptions-item>
        <el-descriptions-item label="处理人">{{ detail.handler || '-' }}</el-descriptions-item>
        <el-descriptions-item label="处理时间">{{ detail.handleTime || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.penaltyEndTime" label="处罚截止">{{ detail.penaltyEndTime }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 创建违规对话框 -->
    <el-dialog v-model="showCreate" title="创建违规记录" width="650px">
      <el-form :model="createForm" label-width="110px">
        <template v-if="activeTab === 'store'">
          <el-form-item label="店铺ID" required>
            <el-input-number v-model="createForm.storeId" :min="1" placeholder="输入店铺ID" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="违规类型" required>
            <el-select v-model="createForm.violationType" placeholder="请选择" style="width: 100%;">
              <el-option label="售假" value="fake" />
              <el-option label="刷单" value="spam" />
              <el-option label="投诉" value="complain" />
              <el-option label="逾期" value="overdue" />
              <el-option label="其他" value="other" />
            </el-select>
          </el-form-item>
        </template>
        <template v-else>
          <el-form-item label="用户ID" required>
            <el-input-number v-model="createForm.userId" :min="1" placeholder="输入用户ID" style="width: 100%;" />
          </el-form-item>
          <el-form-item label="用户名">
            <el-input v-model="createForm.username" placeholder="输入用户名" />
          </el-form-item>
          <el-form-item label="违规类型" required>
            <el-select v-model="createForm.violationType" placeholder="请选择" style="width: 100%;">
              <el-option label="刷单" value="spam" />
              <el-option label="辱骂" value="abuse" />
              <el-option label="欺诈" value="fraud" />
              <el-option label="其他" value="other" />
            </el-select>
          </el-form-item>
        </template>
        <el-form-item label="严重程度" required>
          <el-rate v-model="createForm.severity" :max="5" show-score />
        </el-form-item>
        <el-form-item label="违规描述" required>
          <el-input v-model="createForm.description" type="textarea" :rows="4" placeholder="详细描述违规行为" />
        </el-form-item>
        <el-form-item label="证据">
          <el-input v-model="createForm.evidence" placeholder="证据URL（JSON数组或逗号分隔）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreate = false">取消</el-button>
        <el-button type="danger" @click="handleCreateSubmit" :loading="creating">创建</el-button>
      </template>
    </el-dialog>

    <!-- 执行处罚对话框 -->
    <el-dialog v-model="showPunish" title="执行处罚" width="550px">
      <el-form :model="punishForm" label-width="110px">
        <el-form-item label="处罚对象">
          <span>{{ punishTargetName }}</span>
        </el-form-item>
        <el-form-item label="违规类型">
          <el-tag type="danger">{{ violationTypeLabel(punishForm.violationType) }}</el-tag>
        </el-form-item>
        <el-form-item label="处罚动作" required>
          <el-select v-model="punishForm.penaltyAction" placeholder="请选择处罚动作" style="width: 100%;">
            <template v-if="activeTab === 'store'">
              <el-option label="警告（仅记录）" :value="1" />
              <el-option label="罚款" :value="2" />
              <el-option label="扣除店铺信用分" :value="3" />
              <el-option label="限制上架新商品" :value="4" />
              <el-option label="停业整顿" :value="5" />
              <el-option label="永久清退" :value="6" />
            </template>
            <template v-else>
              <el-option label="警告（仅记录）" :value="0" />
              <el-option label="禁止评论" :value="1" />
              <el-option label="限制下单" :value="2" />
              <el-option label="限制购买金额" :value="3" />
              <el-option label="临时冻结账号" :value="4" />
              <el-option label="永久禁用账号" :value="5" />
            </template>
          </el-select>
        </el-form-item>
        <el-form-item label="处罚描述" required>
          <el-input v-model="punishForm.penalty" placeholder="处罚内容描述" />
        </el-form-item>
        <el-form-item label="处罚时长(天)">
          <el-input-number v-model="punishForm.duration" :min="0" placeholder="留空表示永久" />
          <span style="margin-left: 8px; color: #999; font-size: 12px;">留空=永久</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPunish = false">取消</el-button>
        <el-button type="danger" @click="handlePunishSubmit" :loading="punishing">确认处罚</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import {
  getStoreViolations, createStoreViolation, handleStoreViolation, revokeStoreViolation,
  getUserViolations, createUserViolation, handleUserViolation, revokeUserViolation,
  type StoreViolation, type UserViolation
} from '@/api/admin/violation'

const loading = ref(false)
const creating = ref(false)
const punishing = ref(false)
const searchKeyword = ref('')
const filterType = ref('')
const filterStatus = ref<number | null>(null)
const activeTab = ref<'store' | 'user'>('store')
const tableData = ref<any[]>([])
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDetail = ref(false)
const detail = reactive<any>({})

const showCreate = ref(false)
const createForm = reactive({
  storeId: null as number | null,
  userId: null as number | null,
  username: '',
  violationType: '',
  severity: 1,
  description: '',
  evidence: ''
})

const showPunish = ref(false)
const punishForm = reactive({
  id: null as number | null,
  violationType: '',
  penaltyAction: 1,
  penalty: '',
  duration: null as number | null
})

const punishTargetName = computed(() => {
  const row = tableData.value.find(r => r.id === punishForm.id)
  if (!row) return ''
  return activeTab.value === 'store' ? '店铺#' + row.storeId : (row.username || '用户#' + row.userId)
})

const violationTypeLabel = (type: string) => {
  const map: Record<string, string> = {
    fake: '售假', spam: '刷单', complain: '投诉', overdue: '逾期',
    abuse: '辱骂', fraud: '欺诈', other: '其他'
  }
  return map[type] || type || '-'
}

const statusLabel = (status: number) => {
  const map: Record<number, string> = { 0: '待处理', 1: '已处理', 2: '申诉中', 3: '已撤销' }
  return map[status] || '未知'
}

const statusTagType = (status: number) => {
  const map: Record<number, string> = { 0: 'warning', 1: 'success', 2: 'info', 3: 'info' }
  return map[status] || 'info'
}

const penaltyLabel = (row: any) => {
  if (row.penalty) return row.penalty
  if (row.status === 0) return '待处理'
  const actionMap: Record<number, string> = {
    0: '警告', 1: '禁止评论', 2: '限制下单', 3: '限制金额', 4: '临时冻结', 5: '永久禁用',
  }
  if (activeTab.value === 'store') {
    const storeMap: Record<number, string> = { 1: '警告', 2: '罚款', 3: '扣分', 4: '限上架', 5: '停业整顿', 6: '永久清退' }
    return storeMap[row.penaltyAction] || '-'
  }
  return actionMap[row.penaltyAction] || '-'
}

const penaltyTagType = (row: any) => {
  if (row.status === 0) return 'info'
  if (row.status === 3) return 'success'
  const action = row.penaltyAction
  if (activeTab.value === 'store') return action >= 5 ? 'danger' : action >= 3 ? 'warning' : ''
  return action >= 4 ? 'danger' : action >= 1 ? 'warning' : ''
}

const loadData = async () => {
  loading.value = true
  try {
    const params: any = { page: pagination.page, size: pagination.size }
    if (searchKeyword.value) params.keyword = searchKeyword.value

    let res: any
    if (activeTab.value === 'store') {
      res = await getStoreViolations(params)
    } else {
      res = await getUserViolations(params)
    }

    const data = (res as any)?.data
    if (data && data.records) {
      let records = data.records
      // 前端筛选（后端暂不支持type和status筛选参数）
      if (filterType.value) {
        records = records.filter((r: any) => r.violationType === filterType.value)
      }
      if (filterStatus.value !== null && filterStatus.value !== undefined) {
        records = records.filter((r: any) => r.status === filterStatus.value)
      }
      tableData.value = records
      total.value = records.length
    } else {
      tableData.value = []
      total.value = 0
    }
  } catch (e) {
    console.error('加载违规列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadData()
}

const onTabChange = () => {
  pagination.page = 1
  filterType.value = ''
  filterStatus.value = null
  loadData()
}

const handleView = (row: any) => {
  Object.assign(detail, row)
  showDetail.value = true
}

const handleCreate = () => {
  Object.assign(createForm, {
    storeId: null, userId: null, username: '',
    violationType: '', severity: 1, description: '', evidence: ''
  })
  showCreate.value = true
}

const handleCreateSubmit = async () => {
  if (activeTab.value === 'store') {
    if (!createForm.storeId) { ElMessage.warning('请输入店铺ID'); return }
  } else {
    if (!createForm.userId) { ElMessage.warning('请输入用户ID'); return }
  }
  if (!createForm.violationType) { ElMessage.warning('请选择违规类型'); return }
  if (!createForm.description) { ElMessage.warning('请输入违规描述'); return }

  creating.value = true
  try {
    if (activeTab.value === 'store') {
      await createStoreViolation({
        storeId: createForm.storeId!,
        violationType: createForm.violationType,
        description: createForm.description,
        evidence: createForm.evidence,
        severity: createForm.severity
      } as StoreViolation)
    } else {
      await createUserViolation({
        userId: createForm.userId!,
        username: createForm.username || ('用户#' + createForm.userId),
        violationType: createForm.violationType,
        description: createForm.description,
        evidence: createForm.evidence,
        severity: createForm.severity
      } as UserViolation)
    }
    ElMessage.success('违规记录创建成功')
    showCreate.value = false
    loadData()
  } catch (e) {
    console.error('创建违规失败:', e)
  } finally {
    creating.value = false
  }
}

const handlePunish = (row: any) => {
  Object.assign(punishForm, {
    id: row.id,
    violationType: row.violationType,
    penaltyAction: activeTab.value === 'store' ? 1 : 1,
    penalty: '',
    duration: null
  })
  showPunish.value = true
}

const handlePunishSubmit = async () => {
  if (!punishForm.penalty) { ElMessage.warning('请输入处罚描述'); return }

  punishing.value = true
  try {
    if (activeTab.value === 'store') {
      await handleStoreViolation(punishForm.id!, punishForm.penalty, 'admin', punishForm.duration || undefined)
    } else {
      await handleUserViolation(
        punishForm.id!,
        punishForm.penaltyAction,
        punishForm.penalty,
        'admin',
        punishForm.duration || undefined
      )
    }
    ElMessage.success('处罚已执行')
    showPunish.value = false
    loadData()
  } catch (e) {
    console.error('执行处罚失败:', e)
  } finally {
    punishing.value = false
  }
}

const handleRevoke = async (row: any) => {
  const target = activeTab.value === 'store' ? '店铺#' + row.storeId : (row.username || '用户#' + row.userId)
  try {
    await ElMessageBox.confirm(
      `确定撤销对「${target}」的处罚吗？撤销后将恢复所有被限制的权限。`,
      '撤销处罚确认',
      { type: 'warning', confirmButtonText: '确认撤销' }
    )
    if (activeTab.value === 'store') {
      await revokeStoreViolation(row.id, 'admin')
    } else {
      await revokeUserViolation(row.id, 'admin')
    }
    ElMessage.success('处罚已撤销，权限已恢复')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('撤销处罚失败:', e)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 16px;
}
.pagination {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}
</style>
