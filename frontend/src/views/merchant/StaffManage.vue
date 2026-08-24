<template>
  <div class="staff-manage">
    <el-card>
      <div class="toolbar">
        <span class="tip">子账号管理 — 为店员、客服、仓管创建独立登录账号，不同角色看到不同菜单</span>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增子账号
        </el-button>
      </div>

      <el-table :data="staffList" border stripe v-loading="loading">
        <el-table-column prop="nickname" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号（登录账号）" width="160" />
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            <el-tag size="small" :type="row.role === 'admin' ? 'danger' : row.role === 'operator' ? 'primary' : row.role === 'cs' ? 'success' : 'warning'">
              {{ roleLabel(row.role) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="权限说明" min-width="200">
          <template #default="{ row }">
            <span class="perm-desc">{{ permDesc(row.role) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" size="small" @click="handleToggle(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="editingId ? '编辑子账号' : '新增子账号'" width="500px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="姓名" required>
          <el-input v-model="form.nickname" placeholder="员工姓名" maxlength="20" />
        </el-form-item>
        <el-form-item label="手机号" required>
          <el-input v-model="form.phone" placeholder="作为登录账号" maxlength="11" :disabled="!!editingId" />
        </el-form-item>
        <el-form-item label="密码" :required="!editingId">
          <el-input v-model="form.password" type="password" placeholder="留空不修改" show-password />
        </el-form-item>
        <el-form-item label="角色" required>
          <el-select v-model="form.role" placeholder="请选择角色" style="width: 100%;">
            <el-option label="管理员 — 所有权限" value="admin" />
            <el-option label="运营 — 商品/营销/看数据" value="operator" />
            <el-option label="客服 — 订单/售后" value="cs" />
            <el-option label="仓管 — 订单/发货/库存" value="warehouse" />
          </el-select>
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
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import request from '@/utils/request'

const loading = ref(false)
const submitting = ref(false)
const staffList = ref<any[]>([])

const showDialog = ref(false)
const editingId = ref<number | null>(null)
const form = reactive({ nickname: '', phone: '', password: '', role: 'operator' })

const roleLabel = (r: string) => {
  const m: Record<string, string> = { admin: '管理员', operator: '运营', cs: '客服', warehouse: '仓管' }
  return m[r] || r
}

const permDesc = (r: string) => {
  const m: Record<string, string> = {
    admin: '商品管理、订单处理、营销工具、数据看板、店铺设置、子账号管理',
    operator: '商品管理、营销工具、查看数据看板',
    cs: '查看订单、处理售后、回复评价',
    warehouse: '查看订单、发货、管理库存'
  }
  return m[r] || ''
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await request({ url: '/store/manage/staff/list', method: 'get' })
    staffList.value = (res as any)?.data || []
  } catch (e) { console.error(e) }
  finally { loading.value = false }
}

const handleAdd = () => {
  editingId.value = null
  Object.assign(form, { nickname: '', phone: '', password: '', role: 'operator' })
  showDialog.value = true
}

const handleEdit = (row: any) => {
  editingId.value = row.id
  Object.assign(form, { nickname: row.nickname, phone: row.phone, password: '', role: row.role })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.nickname || !form.phone) { ElMessage.warning('请填写姓名和手机号'); return }
  if (!editingId.value && !form.password) { ElMessage.warning('请输入密码'); return }
  submitting.value = true
  try {
    if (editingId.value) {
      await request({ url: `/store/manage/staff/${editingId.value}`, method: 'put', data: form })
    } else {
      await request({ url: '/store/manage/staff/create', method: 'post', data: form })
    }
    ElMessage.success(editingId.value ? '修改成功' : '创建成功')
    showDialog.value = false
    loadData()
  } catch (e) { console.error(e) }
  finally { submitting.value = false }
}

const handleToggle = async (row: any) => {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}子账号「${row.nickname}」吗？`, '提示', { type: 'warning' })
    await request({ url: `/store/manage/staff/status/${row.id}`, method: 'put', params: { status: row.status === 1 ? 0 : 1 } })
    ElMessage.success(`${action}成功`)
    loadData()
  } catch (e) { if (e !== 'cancel') console.error(e) }
}

onMounted(() => loadData())
</script>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.tip { color: #909399; font-size: 13px; }
.perm-desc { font-size: 12px; color: #909399; }
</style>
