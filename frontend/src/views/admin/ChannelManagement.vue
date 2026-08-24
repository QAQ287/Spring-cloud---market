<template>
  <div class="channel-management">
    <el-card>
      <!-- 渠道分组切换 -->
      <el-tabs v-model="activeGroup" @tab-change="onGroupChange">
        <el-tab-pane label="全部" name="all" />
        <el-tab-pane label="平台渠道" name="platform" />
        <el-tab-pane label="推广渠道" name="marketing" />
        <el-tab-pane label="支付渠道" name="payment" />
      </el-tabs>

      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增渠道
        </el-button>
      </div>
      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column label="渠道分组" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="groupTagType(row.channelGroup)">
              {{ groupLabel(row.channelGroup) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="channelCode" label="渠道编码" width="140" />
        <el-table-column prop="channelName" label="渠道名称" min-width="160" />
        <el-table-column label="渠道类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ row.channelType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="UTM来源" width="110" v-if="showMarketingCols">
          <template #default="{ row }">
            <span v-if="row.utmSource">{{ row.utmSource }}</span>
            <span v-else style="color: #ccc;">-</span>
          </template>
        </el-table-column>
        <el-table-column label="追踪码" width="120" v-if="showMarketingCols" show-overflow-tooltip>
          <template #default="{ row }">
            <span v-if="row.trackingCode">{{ row.trackingCode }}</span>
            <span v-else style="color: #ccc;">-</span>
          </template>
        </el-table-column>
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
    <el-dialog v-model="showDialog" :title="dialogTitle" width="780px">
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="渠道编码" required>
              <el-input v-model="form.channelCode" placeholder="如：douyin_feed" :disabled="!!form.id" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="渠道名称" required>
              <el-input v-model="form.channelName" placeholder="如：抖音信息流" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="渠道分组" required>
              <el-select v-model="form.channelGroup" placeholder="请选择渠道分组" style="width: 100%;" @change="onFormGroupChange">
                <el-option label="平台渠道 (APP/小程序/H5/PC)" value="platform" />
                <el-option label="推广渠道 (营销/流量来源)" value="marketing" />
                <el-option label="支付渠道 (支付宝/微信/银联)" value="payment" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="渠道类型">
              <el-select v-model="form.channelType" placeholder="请选择渠道类型" style="width: 100%;">
                <template v-if="form.channelGroup === 'platform' || form.channelGroup === 'payment'">
                  <el-option label="微信小程序" value="miniapp" />
                  <el-option label="APP" value="app" />
                  <el-option label="H5" value="h5" />
                  <el-option label="PC" value="pc" />
                </template>
                <template v-else>
                  <el-option label="社交媒体" value="social" />
                  <el-option label="搜索引擎" value="search" />
                  <el-option label="线下" value="offline" />
                  <el-option label="直播" value="live" />
                  <el-option label="KOL/达人" value="kol" />
                </template>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <!-- 推广渠道特有字段 -->
        <template v-if="form.channelGroup === 'marketing'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="UTM来源标识">
                <el-input v-model="form.utmSource" placeholder="如：douyin/wechat/baidu" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="渠道追踪码">
                <el-input v-model="form.trackingCode" placeholder="渠道追踪标识码" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="专属落地页">
            <el-input v-model="form.landingPage" placeholder="请输入推广落地页完整URL（选填）" />
          </el-form-item>
          <el-form-item label="分佣规则">
            <el-input v-model="commissionRuleInput" type="textarea" :rows="3"
              placeholder='JSON格式，示例：
{"rate": 0.05, "minAmount": 10, "settlePeriod": "monthly"}' />
            <div style="font-size: 12px; color: #999; margin-top: 2px;">
              rate=分佣比例, minAmount=最低结算金额, settlePeriod=结算周期(monthly/weekly)
            </div>
          </el-form-item>
        </template>
        <!-- 渠道说明 -->
        <el-form-item label="渠道说明">
          <el-input v-model="form.description" placeholder="简要描述渠道用途和特点" />
        </el-form-item>
        <el-form-item label="配置参数" required>
          <el-input v-model="form.config" type="textarea" :rows="4"
            :placeholder="configPlaceholder" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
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
import { getChannelList, createChannel, updateChannel, deleteChannel, updateChannelStatus, type SysChannel } from '@/api/admin/channel'

const allData = ref<SysChannel[]>([])
const tableData = computed(() => {
  let list = activeGroup.value === 'all'
    ? allData.value
    : allData.value.filter(c => c.channelGroup === activeGroup.value)
  const start = (pagination.page - 1) * pagination.size
  return list.slice(start, start + pagination.size)
})

const loading = ref(false)
const submitting = ref(false)
const activeGroup = ref('all')
const total = computed(() => {
  return activeGroup.value === 'all'
    ? allData.value.length
    : allData.value.filter(c => c.channelGroup === activeGroup.value).length
})
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const dialogTitle = ref('新增渠道')
const commissionRuleInput = ref('')

const form = reactive({
  id: null as number | null,
  channelCode: '',
  channelName: '',
  channelType: '',
  channelGroup: 'platform',
  utmSource: '',
  landingPage: '',
  commissionRule: '',
  trackingCode: '',
  description: '',
  config: '',
  status: 1
})

const showMarketingCols = computed(() => {
  return activeGroup.value === 'all' || activeGroup.value === 'marketing'
})

const configPlaceholder = computed(() => {
  if (form.channelGroup === 'marketing') {
    return '{"platform":"douyin","adType":"feed","trackingId":""}'
  }
  return '{"appId":"","appSecret":"","mchId":""}'
})

const groupLabel = (group: string) => {
  const map: Record<string, string> = { platform: '平台', marketing: '推广', payment: '支付' }
  return map[group] || group || '平台'
}
const groupTagType = (group: string) => {
  const map: Record<string, string> = { platform: '', marketing: 'success', payment: 'warning' }
  return map[group] || ''
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getChannelList()
    const data = (res as any)?.data
    if (Array.isArray(data)) {
      allData.value = data
    } else if (data?.records) {
      allData.value = data.records
    }
    pagination.page = 1
  } catch (e) {
    console.error('加载渠道列表失败:', e)
  } finally {
    loading.value = false
  }
}

const onGroupChange = () => {
  pagination.page = 1
}

const onFormGroupChange = () => {
  // 切换分组时清空相关字段
  if (form.channelGroup === 'platform' || form.channelGroup === 'payment') {
    form.utmSource = ''
    form.landingPage = ''
    form.trackingCode = ''
    commissionRuleInput.value = ''
  }
  form.channelType = ''
}

const handleAdd = () => {
  dialogTitle.value = '新增渠道'
  Object.assign(form, {
    id: null, channelCode: '', channelName: '', channelType: '',
    channelGroup: 'platform', utmSource: '', landingPage: '',
    trackingCode: '', description: '', config: '', status: 1
  })
  commissionRuleInput.value = ''
  showDialog.value = true
}

const handleEdit = (row: SysChannel) => {
  dialogTitle.value = '编辑渠道'
  Object.assign(form, {
    id: row.id,
    channelCode: row.channelCode,
    channelName: row.channelName,
    channelType: row.channelType || '',
    channelGroup: row.channelGroup || 'platform',
    utmSource: row.utmSource || '',
    landingPage: row.landingPage || '',
    trackingCode: row.trackingCode || '',
    description: row.description || '',
    config: row.config,
    status: row.status
  })
  commissionRuleInput.value = row.commissionRule || ''
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.channelCode || !form.channelName || !form.channelGroup || !form.config) {
    ElMessage.warning('请填写必填项')
    return
  }
  if (commissionRuleInput.value) {
    try { JSON.parse(commissionRuleInput.value) } catch {
      ElMessage.warning('分佣规则JSON格式不合法')
      return
    }
  }
  submitting.value = true
  try {
    const payload: any = {
      channelCode: form.channelCode,
      channelName: form.channelName,
      channelType: form.channelType,
      channelGroup: form.channelGroup,
      config: form.config,
      status: form.status,
      description: form.description
    }
    if (form.channelGroup === 'marketing') {
      payload.utmSource = form.utmSource
      payload.landingPage = form.landingPage
      payload.trackingCode = form.trackingCode
      if (commissionRuleInput.value) {
        payload.commissionRule = commissionRuleInput.value
      }
    }
    if (form.id) {
      payload.id = form.id
      await updateChannel(payload)
    } else {
      await createChannel(payload)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存渠道失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row: SysChannel, val: boolean) => {
  const newStatus = val ? 1 : 0
  try {
    await updateChannelStatus(row.id!, newStatus)
    row.status = newStatus
    ElMessage.success(val ? '已启用' : '已禁用')
  } catch (e) {
    console.error('切换渠道状态失败:', e)
  }
}

const handleDelete = async (row: SysChannel) => {
  try {
    await ElMessageBox.confirm(`确定要删除渠道「${row.channelName}」吗？`, '提示', { type: 'warning' })
    await deleteChannel(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除渠道失败:', e)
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
