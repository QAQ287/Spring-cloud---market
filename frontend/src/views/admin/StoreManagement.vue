<template>
  <div class="store-management">
    <el-card>
      <el-tabs v-model="activeTab" @tab-change="onTabChange">
        <el-tab-pane label="全部商家" name="all" />
        <el-tab-pane label="待审核申请" name="apply" />
        <el-tab-pane label="已通过" name="1" />
        <el-tab-pane label="已禁用" name="2" />
      </el-tabs>

      <div class="toolbar">
        <el-input v-model="searchKeyword" placeholder="搜索店铺名称/商家账号" style="width: 260px; margin-right: 12px;" clearable @keyup.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
      </div>

      <!-- 已开店列表 -->
      <el-table v-if="activeTab !== 'apply'" :data="stores" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="店铺名称" min-width="180" />
        <el-table-column prop="contactName" label="联系人" width="120" />
        <el-table-column prop="contactPhone" label="联系电话" width="140" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusLabel(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="入驻时间" width="180" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleView(row)">详情</el-button>
            <template v-if="row.status === 1">
              <el-button link type="danger" @click="handleToggleStatus(row, 2)">禁用</el-button>
            </template>
            <template v-if="row.status === 2">
              <el-button link type="success" @click="handleToggleStatus(row, 1)">启用</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <!-- 待审核申请列表 -->
      <el-table v-else :data="applies" border stripe v-loading="loading">
        <el-table-column prop="id" label="申请编号" width="100" />
        <el-table-column prop="storeName" label="店铺名称" min-width="160" />
        <el-table-column prop="storeType" label="店铺类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.storeType === 'enterprise' ? '企业' : '个人' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="legalName" label="法人姓名" width="100" />
        <el-table-column prop="idCardNo" label="身份证号" width="170" />
        <el-table-column prop="phone" label="联系电话" width="130" />
        <el-table-column label="信用代码" width="180" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.businessLicense || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="address" label="地址" min-width="180" show-overflow-tooltip />
        <el-table-column prop="createTime" label="申请时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleViewApply(row)">查看</el-button>
            <el-button link type="success" @click="handleApprove(row)">通过</el-button>
            <el-button link type="danger" @click="handleReject(row)">拒绝</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination">
        <el-pagination
          v-model:current-page="pagination.page" v-model:page-size="pagination.size" :total="total"
          :page-sizes="[10,20,50]" layout="total,sizes,prev,pager,next"
          @current-change="loadData" @size-change="loadData"
        />
      </div>
    </el-card>

    <!-- 已开店详情 -->
    <el-dialog v-model="showDialog" title="店铺详情" width="650px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="店铺ID">{{ currentStore.id }}</el-descriptions-item>
        <el-descriptions-item label="店铺名称">{{ currentStore.name }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ currentStore.contactName }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ currentStore.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ currentStore.address }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTagType(currentStore.status)">{{ statusLabel(currentStore.status) }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="经营范围" :span="2">{{ currentStore.description }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <!-- 入驻申请详情 -->
    <el-dialog v-model="showApplyDialog" title="入驻申请详情" width="650px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="申请编号">{{ currentApply.id }}</el-descriptions-item>
        <el-descriptions-item label="店铺名称">{{ currentApply.storeName }}</el-descriptions-item>
        <el-descriptions-item label="店铺类型">
          <el-tag size="small">{{ currentApply.storeType === 'enterprise' ? '企业店铺' : '个人店铺' }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ currentApply.phone }}</el-descriptions-item>
        <el-descriptions-item label="法人姓名">{{ currentApply.legalName }}</el-descriptions-item>
        <el-descriptions-item label="身份证号">{{ currentApply.idCardNo }}</el-descriptions-item>
        <el-descriptions-item label="信用代码" :span="2">{{ currentApply.businessLicense || '未填写（个人店铺）' }}</el-descriptions-item>
        <el-descriptions-item label="地址" :span="2">{{ currentApply.address }}</el-descriptions-item>
        <el-descriptions-item label="描述" :span="2">{{ currentApply.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="资质图片" :span="2">{{ currentApply.images || '未上传' }}</el-descriptions-item>
        <el-descriptions-item label="申请时间">{{ currentApply.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="currentApply.status === 0 ? 'warning' : currentApply.status === 1 ? 'success' : 'danger'" size="small">
            {{ currentApply.status === 0 ? '待审核' : currentApply.status === 1 ? '已通过' : '已拒绝' }}
          </el-tag>
        </el-descriptions-item>
      </el-descriptions>
      <template v-if="currentApply.status === 0" #footer>
        <el-button @click="showApplyDialog = false">取消</el-button>
        <el-button type="success" @click="showApplyDialog = false; handleApprove(currentApply)">审核通过</el-button>
        <el-button type="danger" @click="showApplyDialog = false; handleReject(currentApply)">驳回</el-button>
      </template>
    </el-dialog>

    <!-- 拒绝原因 -->
    <el-dialog v-model="showRejectDialog" title="拒绝原因" width="500px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" placeholder="请填写拒绝原因，将展示给商家" />
      <template #footer>
        <el-button @click="showRejectDialog = false">取消</el-button>
        <el-button type="danger" @click="confirmReject">确认拒绝</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStoreList, getStoreDetail, updateStoreStatus } from '@/api/admin/store-manage'
import request from '@/utils/request'

const loading = ref(false)
const searchKeyword = ref('')
const activeTab = ref('all')
const stores = ref<any[]>([])
const applies = ref<any[]>([])
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const showApplyDialog = ref(false)
const showRejectDialog = ref(false)
const rejectReason = ref('')
const pendingRejectId = ref<number | null>(null)
const currentStore = reactive<any>({})
const currentApply = reactive<any>({})

const statusLabel = (s: number) => ({ 0: '待审核', 1: '正常', 2: '禁用', 3: '关闭' } as any)[s] || '未知'
const statusTagType = (s: number) => ({ 0: 'warning', 1: 'success', 2: 'danger', 3: 'info' } as any)[s] || 'info'

const loadData = async () => {
  loading.value = true
  try {
    if (activeTab.value === 'apply') {
      // 加载入驻申请列表
      const res = await request({ url: '/store/manage/apply/pending', method: 'get' })
      const data = (res as any)?.data
      applies.value = Array.isArray(data) ? data : (data?.records || [])
      total.value = applies.value.length
    } else {
      // 加载已开店列表
      const params: any = { page: pagination.page, size: pagination.size }
      if (searchKeyword.value) params.keyword = searchKeyword.value
      if (activeTab.value !== 'all') params.status = Number(activeTab.value)
      const res = await getStoreList(params)
      const data = (res as any)?.data
      stores.value = data?.records || []
      total.value = data?.total || 0
    }
  } catch (e) { console.error(e) }
  finally { loading.value = false }
}

const handleSearch = () => { pagination.page = 1; loadData() }
const onTabChange = () => { pagination.page = 1; loadData() }

const handleView = async (row: any) => {
  try {
    const res = await getStoreDetail(row.id)
    Object.assign(currentStore, (res as any)?.data || row)
  } catch { Object.assign(currentStore, row) }
  showDialog.value = true
}

const handleViewApply = (row: any) => {
  Object.assign(currentApply, row)
  showApplyDialog.value = true
}

const handleApprove = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确认通过「${row.storeName}」的入驻申请？通过后将自动创建店铺并赋予商家角色。`, '审核通过', { type: 'warning', confirmButtonText: '确认通过' })
    await request({ url: `/store/manage/apply/audit/${row.id}`, method: 'post', params: { status: 1, auditor: 'admin' } })
    ElMessage.success('审核通过，店铺已创建，商家角色已生效')
    loadData()
  } catch (e) { if (e !== 'cancel') console.error(e) }
}

const handleReject = (row: any) => {
  pendingRejectId.value = row.id
  rejectReason.value = ''
  showRejectDialog.value = true
}

const confirmReject = async () => {
  if (!pendingRejectId.value) return
  try {
    await request({ url: `/store/manage/apply/audit/${pendingRejectId.value}`, method: 'post', params: { status: 2, auditor: 'admin', reason: rejectReason.value } })
    ElMessage.success('已拒绝该申请')
    showRejectDialog.value = false
    loadData()
  } catch (e) { console.error(e) }
}

const handleToggleStatus = async (row: any, newStatus: number) => {
  const action = newStatus === 2 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}店铺「${row.name}」吗？`, '提示', { type: 'warning' })
    await updateStoreStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    loadData()
  } catch (e) { if (e !== 'cancel') console.error(e) }
}

onMounted(() => loadData())
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
.pagination { margin-top: 15px; display: flex; justify-content: flex-end; }
</style>
