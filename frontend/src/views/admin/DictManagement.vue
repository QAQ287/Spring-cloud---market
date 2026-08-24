<template>
  <div class="dict-management">
    <el-card>
      <!-- 字典分组快速切换 -->
      <div class="toolbar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索字典编码/名称/项值"
          clearable
          style="width: 240px; margin-right: 10px;"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="activeDictCode" placeholder="按字典编码筛选" clearable style="width: 180px; margin-right: 10px;" @change="onDictCodeChange">
          <el-option
            v-for="item in dictCodeOptions"
            :key="item.code"
            :label="`${item.name} (${item.code})`"
            :value="item.code"
          />
        </el-select>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增字典项
        </el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column label="字典编码" width="180">
          <template #default="{ row }">
            <el-tag>{{ row.dictCode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dictName" label="字典名称" width="160" />
        <el-table-column prop="itemKey" label="项键" width="140" />
        <el-table-column prop="itemValue" label="项值" min-width="150" />
        <el-table-column prop="cssClass" label="CSS类名" width="120">
          <template #default="{ row }">
            <span v-if="row.cssClass" :class="row.cssClass" style="padding: 2px 8px; border-radius: 4px; font-size: 12px;">{{ row.cssClass }}</span>
            <span v-else style="color: #ccc;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="150" show-overflow-tooltip />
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
    <el-dialog v-model="showDialog" :title="dialogTitle" width="650px">
      <el-form :model="form" label-width="110px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="字典编码" required>
              <el-input v-model="form.dictCode" placeholder="如：product_type" :disabled="!!form.id">
                <template #append>
                  <el-select v-model="form.dictCode" filterable placeholder="选择已有编码" style="width: 140px;" v-if="!form.id" @change="onDictCodeSelect">
                    <el-option
                      v-for="item in dictCodeOptions"
                      :key="item.code"
                      :label="item.name"
                      :value="item.code"
                    />
                  </el-select>
                </template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="字典名称" required>
              <el-input v-model="form.dictName" placeholder="如：商品类型" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="项键" required>
              <el-input v-model="form.itemKey" placeholder="如：physical" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="项值" required>
              <el-input v-model="form.itemValue" placeholder="如：实物商品" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="CSS类名">
              <el-input v-model="form.cssClass" placeholder="用于前端标签样式" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序">
              <el-input-number v-model="form.sort" :min="0" style="width: 100%;" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">正常</el-radio>
                <el-radio :value="0">禁用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="用于说明此项的用途" />
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon style="margin-top: 8px;">
          提示：同一字典编码（dictCode）下的多个项组成一个下拉选项组，前端表单会自动同步。
        </el-alert>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 字典编码分组概览 -->
    <el-card style="margin-top: 16px;">
      <template #header>
        <span style="font-weight: bold;">字典编码分组概览</span>
        <span style="color: #999; font-size: 12px; margin-left: 8px;">共 {{ dictCodeOptions.length }} 个字典组</span>
      </template>
      <el-row :gutter="12">
        <el-col v-for="item in dictCodeOptions" :key="item.code" :span="8" style="margin-bottom: 8px;">
          <el-button
            :type="activeDictCode === item.code ? 'primary' : ''"
            size="small"
            style="width: 100%; text-align: left;"
            @click="activeDictCode = item.code; onDictCodeChange()"
          >
            <span style="font-weight: 500;">{{ item.name }}</span>
            <span style="color: #999; margin-left: 6px; font-size: 11px;">{{ item.code }}</span>
          </el-button>
        </el-col>
      </el-row>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getDictList, createDict, updateDict, deleteDict, type SysDict } from '@/api/admin/dict'

const allData = ref<SysDict[]>([])
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const activeDictCode = ref('')
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

// 按字典编码去重，生成分组选项
const dictCodeOptions = computed(() => {
  const map = new Map<string, string>()
  allData.value.forEach(d => {
    if (!map.has(d.dictCode)) {
      map.set(d.dictCode, d.dictName)
    }
  })
  return Array.from(map.entries()).map(([code, name]) => ({ code, name }))
})

// 过滤后的表格数据
const tableData = computed(() => {
  let list = allData.value
  // 按字典编码筛选
  if (activeDictCode.value) {
    list = list.filter(d => d.dictCode === activeDictCode.value)
  }
  // 关键词搜索
  if (searchKeyword.value) {
    const kw = searchKeyword.value.toLowerCase()
    list = list.filter(d =>
      d.dictCode.toLowerCase().includes(kw) ||
      d.dictName.toLowerCase().includes(kw) ||
      d.itemKey.toLowerCase().includes(kw) ||
      d.itemValue.toLowerCase().includes(kw)
    )
  }
  total.value = list.length
  const start = (pagination.page - 1) * pagination.size
  return list.slice(start, start + pagination.size)
})

const showDialog = ref(false)
const dialogTitle = ref('新增字典项')
const form = reactive({
  id: null as number | null,
  dictCode: '',
  dictName: '',
  itemKey: '',
  itemValue: '',
  cssClass: '',
  sort: 0,
  status: 1,
  remark: ''
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDictList()
    const data = (res as any)?.data
    if (Array.isArray(data)) {
      allData.value = data
    } else if (data?.records) {
      allData.value = data.records
    }
  } catch (e) {
    console.error('加载字典列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
}

const onDictCodeChange = () => {
  searchKeyword.value = ''
  pagination.page = 1
}

const onDictCodeSelect = (code: string) => {
  const found = dictCodeOptions.value.find(o => o.code === code)
  if (found) {
    form.dictName = found.name
  }
}

const handleAdd = () => {
  dialogTitle.value = '新增字典项'
  Object.assign(form, {
    id: null, dictCode: '', dictName: '', itemKey: '',
    itemValue: '', cssClass: '', sort: 0, status: 1, remark: ''
  })
  showDialog.value = true
}

const handleEdit = (row: SysDict) => {
  dialogTitle.value = '编辑字典项'
  Object.assign(form, {
    id: row.id,
    dictCode: row.dictCode,
    dictName: row.dictName,
    itemKey: row.itemKey,
    itemValue: row.itemValue,
    cssClass: row.cssClass || '',
    sort: row.sort || 0,
    status: row.status,
    remark: row.remark || ''
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.dictCode || !form.dictName || !form.itemKey || !form.itemValue) {
    ElMessage.warning('请填写必填项')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateDict(form as any)
    } else {
      await createDict(form as any)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存字典失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row: SysDict) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除字典项「${row.dictName} - ${row.itemValue}」吗？\n删除后前端相关下拉选项将不再显示此项。`,
      '删除确认',
      { type: 'warning' }
    )
    await deleteDict(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除字典失败:', e)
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
