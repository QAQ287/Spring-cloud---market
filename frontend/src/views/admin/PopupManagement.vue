<template>
  <div class="popup-management">
    <el-card>
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增弹窗
        </el-button>
      </div>
      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column prop="title" label="弹窗标题" min-width="150" />
        <el-table-column label="弹窗图片" width="100">
          <template #default="{ row }">
            <el-image
              v-if="row.imageUrl"
              :src="row.imageUrl"
              :preview-src-list="[row.imageUrl]"
              fit="cover"
              style="width: 60px; height: 60px; border-radius: 4px;"
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="展示位置" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ positionLabel(row.position) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="展示频次" width="100">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ frequencyLabel(row.frequency) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="可关闭" width="80">
          <template #default="{ row }">
            <el-tag size="small" :type="row.closeable === 0 ? 'danger' : 'success'">
              {{ row.closeable === 0 ? '不可' : '可' }}关闭
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" />
        <el-table-column label="状态" width="140">
          <template #default="{ row }">
            <el-switch
              :model-value="row.status === 1"
              active-text="启用"
              inactive-text="禁用"
              @change="(val: boolean) => handleToggleStatus(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column prop="endTime" label="结束时间" width="170" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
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
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="dialogTitle" width="750px">
      <el-form :model="form" label-width="110px">
        <el-form-item label="弹窗标题" required>
          <el-input v-model="form.title" placeholder="请输入弹窗标题" />
        </el-form-item>
        <el-form-item label="弹窗图片" required>
          <el-input v-model="form.imageUrl" placeholder="请输入图片URL" />
        </el-form-item>
        <el-form-item label="跳转链接">
          <el-input v-model="form.linkUrl" placeholder="请输入点击跳转链接（选填）" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="展示位置" required>
              <el-select v-model="form.position" placeholder="请选择" style="width: 100%;">
                <el-option label="首页" value="home" />
                <el-option label="商品详情页" value="product" />
                <el-option label="购物车" value="cart" />
                <el-option label="个人中心" value="profile" />
                <el-option label="支付完成页" value="payment" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示频次" required>
              <el-select v-model="form.frequency" placeholder="请选择" style="width: 100%;">
                <el-option label="每次打开都展示" value="always" />
                <el-option label="每天展示一次" value="daily" />
                <el-option label="仅首次展示" value="once" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" style="width: 100%;" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">启用</el-radio>
                <el-radio :value="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="用户可关闭">
              <el-radio-group v-model="form.closeable">
                <el-radio :value="1">可关闭</el-radio>
                <el-radio :value="0">不可关闭</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="展示时间">
          <el-date-picker
            v-model="form.timeRange"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%;"
          />
        </el-form-item>
        <el-form-item label="定向人群">
          <div style="width: 100%;">
            <el-input v-model="targetAudienceInput" type="textarea" :rows="4"
              placeholder='JSON格式配置定向人群，示例：
{"userLevels": [1,2,3], "tags": ["vip","new_user"], "regions": ["广东","北京"]}
留空则表示全部用户' />
            <div style="margin-top: 4px; font-size: 12px; color: #999;">
              支持按会员等级(userLevels)、用户标签(tags)、地区(regions)定向，留空表示全部用户可见
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getPopupList, createPopup, updatePopup, deletePopup, updatePopupStatus, type SysPopup } from '@/api/admin/popup'

const allData = ref<SysPopup[]>([])
const tableData = computed(() => {
  const start = (pagination.page - 1) * pagination.size
  return allData.value.slice(start, start + pagination.size)
})

const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const dialogTitle = ref('新增弹窗')
const targetAudienceInput = ref('')

const form = reactive({
  id: null as number | null,
  title: '',
  imageUrl: '',
  linkUrl: '',
  position: '',
  frequency: 'always',
  closeable: 1,
  sort: 0,
  status: 1,
  timeRange: [] as string[]
})

const positionLabel = (position: string) => {
  const map: Record<string, string> = {
    home: '首页', product: '商品详情', cart: '购物车', profile: '个人中心', payment: '支付完成'
  }
  return map[position] || position
}

const frequencyLabel = (freq: string) => {
  const map: Record<string, string> = { once: '仅首次', daily: '每天一次', always: '每次打开' }
  return map[freq || 'always'] || freq || '每次打开'
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getPopupList()
    const data = (res as any)?.data
    if (Array.isArray(data)) {
      allData.value = data
      total.value = data.length
    } else if (data?.records) {
      allData.value = data.records
      total.value = data.total || data.records.length
    }
  } catch (e) {
    console.error('加载弹窗列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  dialogTitle.value = '新增弹窗'
  Object.assign(form, {
    id: null, title: '', imageUrl: '', linkUrl: '', position: '',
    frequency: 'always', closeable: 1, sort: 0, status: 1, timeRange: []
  })
  targetAudienceInput.value = ''
  showDialog.value = true
}

const handleEdit = (row: SysPopup) => {
  dialogTitle.value = '编辑弹窗'
  const timeRange: string[] = []
  if (row.startTime) timeRange.push(row.startTime)
  if (row.endTime) timeRange.push(row.endTime)
  Object.assign(form, {
    id: row.id,
    title: row.title,
    imageUrl: row.imageUrl,
    linkUrl: row.linkUrl || '',
    position: row.position,
    frequency: row.frequency || 'always',
    closeable: row.closeable ?? 1,
    sort: row.sort || 0,
    status: row.status,
    timeRange
  })
  targetAudienceInput.value = row.targetAudience || ''
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.title || !form.position || !form.imageUrl) {
    ElMessage.warning('请填写必填项')
    return
  }
  // 验证定向人群JSON
  if (targetAudienceInput.value) {
    try {
      JSON.parse(targetAudienceInput.value)
    } catch {
      ElMessage.warning('定向人群JSON格式不合法，请检查或留空')
      return
    }
  }
  submitting.value = true
  try {
    const payload: any = {
      title: form.title,
      imageUrl: form.imageUrl,
      linkUrl: form.linkUrl || '',
      position: form.position,
      frequency: form.frequency,
      closeable: form.closeable,
      sort: form.sort,
      status: form.status
    }
    if (targetAudienceInput.value) {
      payload.targetAudience = targetAudienceInput.value
    }
    if (form.timeRange && form.timeRange.length === 2) {
      payload.startTime = form.timeRange[0]
      payload.endTime = form.timeRange[1]
    }
    if (form.id) {
      payload.id = form.id
      await updatePopup(payload)
    } else {
      await createPopup(payload)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存弹窗失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row: SysPopup, val: boolean) => {
  const newStatus = val ? 1 : 0
  try {
    await updatePopupStatus(row.id!, newStatus)
    row.status = newStatus
    ElMessage.success(val ? '已启用' : '已禁用')
  } catch (e) {
    console.error('切换弹窗状态失败:', e)
  }
}

const handleDelete = async (row: SysPopup) => {
  try {
    await ElMessageBox.confirm(`确定要删除弹窗「${row.title}」吗？`, '提示', { type: 'warning' })
    await deletePopup(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除弹窗失败:', e)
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
