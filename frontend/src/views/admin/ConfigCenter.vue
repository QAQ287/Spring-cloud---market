<template>
  <div class="config-center">
    <el-card>
      <!-- 配置分组 -->
      <el-tabs v-model="activeGroup" @tab-change="onTabChange">
        <el-tab-pane v-for="group in groups" :key="group.key" :label="group.label" :name="group.key" />
      </el-tabs>

      <!-- 配置列表 -->
      <el-table :data="configs" border stripe v-loading="loading">
        <el-table-column prop="configName" label="配置名称" width="200" />
        <el-table-column prop="configKey" label="配置键" width="220" />
        <el-table-column label="配置值" min-width="300">
          <template #default="{ row }">
            <template v-if="editingId === row.id">
              <!-- 布尔类型配置使用开关 -->
              <el-switch
                v-if="isBoolConfig(row.configValue)"
                v-model="editingBoolValue"
                active-text="开启"
                inactive-text="关闭"
                inline-prompt
              />
              <!-- 数字类型使用数字输入 -->
              <el-input-number
                v-else-if="isNumberConfig(row.configValue)"
                v-model="editingNumberValue"
                :min="0"
                :step="row.configKey?.includes('rate') ? 0.01 : 1"
                style="width: 200px;"
              />
              <!-- 长文本使用textarea -->
              <el-input
                v-else-if="isLongText(row.configValue)"
                v-model="editingValue"
                type="textarea"
                :rows="3"
              />
              <!-- 默认文本输入 -->
              <el-input v-else v-model="editingValue" size="small" />
            </template>
            <span v-else>
              <template v-if="isBoolConfig(row.configValue)">
                <el-tag :type="row.configValue === 'true' ? 'success' : 'danger'" size="small">
                  {{ row.configValue === 'true' ? '开启' : '关闭' }}
                </el-tag>
              </template>
              <span v-else-if="isLongText(row.configValue)" style="white-space: pre-wrap;">{{ row.configValue }}</span>
              <span v-else>{{ row.configValue }}</span>
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="说明" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="editingId === row.id">
              <el-button link type="success" @click="handleSave(row)">保存</el-button>
              <el-button link @click="handleCancelEdit">取消</el-button>
            </template>
            <template v-else>
              <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
              <el-button
                v-if="row.isSystem !== 1"
                link type="danger"
                @click="handleReset(row)"
              >重置</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getConfigList, saveConfig, type SysConfig } from '@/api/admin/config'

const groups = [
  { key: 'basic', label: '基础配置' },
  { key: 'order', label: '订单配置' },
  { key: 'cart', label: '购物车配置' },
  { key: 'pay', label: '支付配置' },
  { key: 'points', label: '积分配置' },
  { key: 'marketing', label: '营销配置' },
  { key: 'security', label: '安全配置' },
  { key: 'maintenance', label: '维护配置' }
]

const activeGroup = ref('basic')
const editingId = ref<number | null>(null)
const editingValue = ref('')
const editingBoolValue = ref(false)
const editingNumberValue = ref(0)
const loading = ref(false)

const allConfigs = ref<SysConfig[]>([])

// 当前分组下显示的配置
const configs = ref<SysConfig[]>([])

// 判断配置值类型
const isBoolConfig = (val: string) => val === 'true' || val === 'false'
const isNumberConfig = (val: string) => !isNaN(Number(val)) && val !== '' && !val.includes('http')
const isLongText = (val: string) => (val?.length || 0) > 50 || val?.includes('\n')

const filterConfigs = () => {
  configs.value = allConfigs.value.filter(c => c.configType === activeGroup.value)
}

const loadConfigs = async () => {
  loading.value = true
  try {
    const res = await getConfigList()
    const data = (res as any)?.data
    allConfigs.value = Array.isArray(data) ? data : []
    filterConfigs()
  } catch (e) {
    console.error('加载配置列表失败:', e)
  } finally {
    loading.value = false
  }
}

const onTabChange = () => {
  editingId.value = null
  filterConfigs()
}

const handleEdit = (row: SysConfig) => {
  editingId.value = row.id!
  if (isBoolConfig(row.configValue)) {
    editingBoolValue.value = row.configValue === 'true'
  } else if (isNumberConfig(row.configValue)) {
    editingNumberValue.value = Number(row.configValue)
  } else {
    editingValue.value = row.configValue
  }
}

const handleCancelEdit = () => {
  editingId.value = null
}

const handleSave = async (row: SysConfig) => {
  let newValue: string
  if (isBoolConfig(row.configValue)) {
    newValue = editingBoolValue.value ? 'true' : 'false'
  } else if (isNumberConfig(row.configValue)) {
    newValue = String(editingNumberValue.value)
  } else {
    newValue = editingValue.value
  }

  try {
    const payload = {
      id: row.id,
      configKey: row.configKey,
      configName: row.configName,
      configType: row.configType,
      configValue: newValue,
      remark: row.remark
    } as SysConfig
    await saveConfig(payload)
    row.configValue = newValue
    ElMessage.success('配置已保存，已实时生效')
    editingId.value = null
  } catch (e) {
    console.error('保存配置失败:', e)
  }
}

const handleReset = async (row: SysConfig) => {
  try {
    await ElMessageBox.confirm(
      `确定要重置配置「${row.configName}」为系统默认值吗？`,
      '重置确认',
      { type: 'warning' }
    )
    const res = await getConfigList()
    const data = (res as any)?.data
    const all = Array.isArray(data) ? data : []
    const updated = all.find((c: SysConfig) => c.configKey === row.configKey)
    if (updated) {
      row.configValue = updated.configValue
    }
    ElMessage.success('已重置为默认值')
    editingId.value = null
  } catch (e) {
    if (e !== 'cancel') console.error('重置配置失败:', e)
  }
}

onMounted(() => {
  loadConfigs()
})
</script>

<style scoped>
</style>
