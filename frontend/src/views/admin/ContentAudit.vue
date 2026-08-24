<template>
  <div class="content-audit">
    <el-card>
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="商品审核" name="product" />
        <el-tab-pane label="店铺审核" name="store" />
      </el-tabs>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag>{{ targetTypeLabel(row.targetType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="targetId" label="目标ID" width="100" />
        <el-table-column label="内容" min-width="250">
          <template #default="{ row }">
            {{ truncateContent(row.content) }}
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'warning' : row.status === 1 ? 'success' : 'danger'">
              {{ row.status === 0 ? '待审核' : row.status === 1 ? '已通过' : '已拒绝' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="提交时间" width="180" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              link
              type="success"
              @click="handlePass(row)"
            >通过</el-button>
            <el-button
              v-if="row.status === 0"
              link
              type="danger"
              @click="handleReject(row)"
            >拒绝</el-button>
            <span v-if="row.status !== 0" style="color: #999;">已处理</span>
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
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPendingAudits, passAudit, rejectAudit, type ContentAudit } from '@/api/admin/audit'

const loading = ref(false)
const activeTab = ref('product')
const tableData = ref<ContentAudit[]>([])
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const targetTypeLabel = (type: string) => {
  const map: Record<string, string> = {
    product: '商品',
    store: '店铺'
  }
  return map[type] || type
}

const truncateContent = (content: string) => {
  if (!content) return ''
  return content.length > 80 ? content.substring(0, 80) + '...' : content
}

const handleTabChange = () => {
  pagination.page = 1
  loadData()
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getPendingAudits({
      page: pagination.page,
      size: pagination.size,
      targetType: activeTab.value
    })
    const data = (res as any)?.data
    if (data?.records) {
      tableData.value = data.records
      total.value = data.total || 0
    } else if (Array.isArray(data)) {
      tableData.value = data
      total.value = data.length
    }
  } catch (e) {
    console.error('加载审核列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handlePass = async (row: ContentAudit) => {
  try {
    await ElMessageBox.confirm('确定通过该内容吗？', '提示', { type: 'warning' })
    await passAudit(row.id, 'admin')
    ElMessage.success('审核通过')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('审核通过失败:', e)
  }
}

const handleReject = async (row: ContentAudit) => {
  try {
    const { value: reason } = await ElMessageBox.prompt('请输入拒绝原因', '拒绝审核', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      inputPlaceholder: '请输入拒绝原因'
    })
    if (!reason) return
    await rejectAudit(row.id, 'admin', reason)
    ElMessage.success('已拒绝')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('审核拒绝失败:', e)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.pagination {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}
</style>
