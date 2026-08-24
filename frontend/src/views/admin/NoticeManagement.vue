<template>
  <div class="notice-management">
    <el-card>
      <div class="toolbar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索标题/副标题"
          clearable
          style="width: 200px; margin-right: 10px;"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="searchType" placeholder="公告类型" clearable style="width: 130px; margin-right: 10px;">
          <el-option label="系统公告" value="system" />
          <el-option label="活动公告" value="activity" />
          <el-option label="维护公告" value="maintain" />
          <el-option label="政策变更" value="policy" />
          <el-option label="滚动通知" value="scroll" />
          <el-option label="横幅通告" value="banner" />
        </el-select>
        <el-select v-model="searchStatus" placeholder="状态" clearable style="width: 110px; margin-right: 10px;">
          <el-option label="已发布" :value="1" />
          <el-option label="草稿" :value="0" />
          <el-option label="已下架" :value="2" />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增公告
        </el-button>
      </div>
      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column prop="title" label="公告标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="typeTagType(row.type)">{{ typeLabel(row.type) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="展示位置" width="110">
          <template #default="{ row }">
            <el-tag size="small">{{ positionLabel(row.position) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="优先级" width="80" align="center">
          <template #default="{ row }">
            {{ row.priority ?? 0 }}
          </template>
        </el-table-column>
        <el-table-column label="可关闭" width="80" align="center">
          <template #default="{ row }">
            <span :style="{ color: row.closeable === 0 ? '#f56c6c' : '#67c23a' }">
              {{ row.closeable === 0 ? '否' : '是' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="effectiveTime" label="生效时间" width="170" />
        <el-table-column prop="expireTime" label="失效时间" width="170" />
        <el-table-column prop="publishTime" label="发布时间" width="170" />
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button
              v-if="row.status === 0"
              link type="success"
              @click="handlePublish(row)"
            >发布</el-button>
            <el-button
              v-if="row.status === 1"
              link type="warning"
              @click="handleUnpublish(row)"
            >下架</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="dialogTitle" width="750px">
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="16">
            <el-form-item label="公告标题" required>
              <el-input v-model="form.title" placeholder="请输入公告标题" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="优先级">
              <el-input-number v-model="form.priority" :min="0" :max="9999" placeholder="越大越前" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="副标题/摘要">
          <el-input v-model="form.subtitle" placeholder="选填，公告列表展示的摘要信息" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="公告类型" required>
              <el-select v-model="form.type" placeholder="请选择公告类型" style="width: 100%;">
                <el-option label="系统公告" value="system" />
                <el-option label="活动公告" value="activity" />
                <el-option label="维护公告" value="maintain" />
                <el-option label="政策变更" value="policy" />
                <el-option label="滚动通知（首页顶部滚动条）" value="scroll" />
                <el-option label="横幅通告（页面横幅）" value="banner" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示位置" required>
              <el-select v-model="form.position" placeholder="请选择展示位置" style="width: 100%;">
                <el-option label="首页顶部" value="home_top" />
                <el-option label="首页弹窗" value="home_popup" />
                <el-option label="用户端全局" value="customer" />
                <el-option label="商家端全局" value="merchant" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="公告内容" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="请输入公告内容，支持HTML标签" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="生效时间">
              <el-date-picker v-model="form.effectiveTime" type="datetime"
                placeholder="选择生效时间" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="失效时间">
              <el-date-picker v-model="form.expireTime" type="datetime"
                placeholder="留空表示长期有效" value-format="YYYY-MM-DD HH:mm:ss" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">已发布</el-radio>
                <el-radio :value="0">草稿</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="用户可关闭">
              <el-radio-group v-model="form.closeable">
                <el-radio :value="1">可关闭</el-radio>
                <el-radio :value="0">不可关闭</el-radio>
              </el-radio-group>
              <div style="font-size: 12px; color: #f56c6c; margin-top: 2px;" v-if="form.closeable === 0">
                重要公告建议设为不可关闭
              </div>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getNoticeList, createNotice, updateNotice, deleteNotice, publishNotice, unpublishNotice, type SysNotice } from '@/api/admin/notice'

const tableData = ref<SysNotice[]>([])
const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const searchKeyword = ref('')
const searchType = ref('')
const searchStatus = ref<number | undefined>(undefined)

const showDialog = ref(false)
const dialogTitle = ref('新增公告')
const form = reactive({
  id: null as number | null,
  title: '',
  subtitle: '',
  type: '',
  position: '',
  content: '',
  status: 1,
  closeable: 1,
  priority: 0,
  effectiveTime: null as string | null,
  expireTime: null as string | null
})

// 标签映射
const typeLabel = (type: string) => {
  const map: Record<string, string> = {
    system: '系统', activity: '活动', maintain: '维护', policy: '政策', scroll: '滚动', banner: '横幅'
  }
  return map[type] || type
}
const typeTagType = (type: string) => {
  const map: Record<string, string> = {
    system: '', activity: 'success', maintain: 'warning', policy: 'info', scroll: 'danger', banner: ''
  }
  return map[type] || ''
}
const positionLabel = (pos: string) => {
  const map: Record<string, string> = {
    home_top: '首页顶部', home_popup: '首页弹窗', customer: '用户端', merchant: '商家端'
  }
  return map[pos] || pos
}
const statusLabel = (s: number) => {
  const map: Record<number, string> = { 0: '草稿', 1: '已发布', 2: '已下架' }
  return map[s] || '未知'
}
const statusTagType = (s: number) => {
  const map: Record<number, string> = { 0: 'info', 1: 'success', 2: 'warning' }
  return map[s] || 'info'
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getNoticeList({
      page: pagination.page,
      size: pagination.size,
      keyword: searchKeyword.value || undefined,
      type: searchType.value || undefined,
      status: searchStatus.value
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
    console.error('加载公告列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadData()
}

const handleAdd = () => {
  dialogTitle.value = '新增公告'
  Object.assign(form, {
    id: null, title: '', subtitle: '', type: '', position: '',
    content: '', status: 1, closeable: 1, priority: 0,
    effectiveTime: null, expireTime: null
  })
  showDialog.value = true
}

const handleEdit = (row: SysNotice) => {
  dialogTitle.value = '编辑公告'
  Object.assign(form, {
    id: row.id,
    title: row.title,
    subtitle: row.subtitle || '',
    type: row.type,
    position: row.position,
    content: row.content,
    status: row.status,
    closeable: row.closeable ?? 1,
    priority: row.priority ?? 0,
    effectiveTime: row.effectiveTime || null,
    expireTime: row.expireTime || null
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.title || !form.type || !form.position || !form.content) {
    ElMessage.warning('请填写必填项')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateNotice(form as any)
    } else {
      await createNotice(form as any)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存公告失败:', e)
  } finally {
    submitting.value = false
  }
}

const handlePublish = async (row: SysNotice) => {
  try {
    await ElMessageBox.confirm(`确定要发布公告「${row.title}」吗？`, '提示', { type: 'warning' })
    await publishNotice(row.id!)
    ElMessage.success('发布成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('发布公告失败:', e)
  }
}

const handleUnpublish = async (row: SysNotice) => {
  try {
    await ElMessageBox.confirm(`确定要下架公告「${row.title}」吗？`, '提示', { type: 'warning' })
    await unpublishNotice(row.id!)
    ElMessage.success('已下架')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('下架公告失败:', e)
  }
}

const handleDelete = async (row: SysNotice) => {
  try {
    await ElMessageBox.confirm(`确定要删除公告「${row.title}」吗？`, '提示', { type: 'warning' })
    await deleteNotice(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除公告失败:', e)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}
.pagination {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}
</style>
