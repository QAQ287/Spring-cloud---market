<template>
  <div class="staff-management">
    <el-card>
      <div class="toolbar">
        <el-input v-model="searchKeyword" placeholder="搜索姓名/手机号" style="width: 240px; margin-right: 12px;" clearable @keyup.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增员工
        </el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="员工姓名" width="120" />
        <el-table-column prop="phone" label="手机号（登录账号）" width="160" />
        <el-table-column label="角色" width="140">
          <template #default="{ row }">
            <el-tag :type="row.roleKey === 'admin' ? 'danger' : 'primary'" size="small">
              {{ row.roleName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">
              {{ statusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="激活链接" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            <template v-if="row.status === 2">
              <span style="font-size: 12px; color: #909399;">{{ activationUrl(row) }}</span>
            </template>
            <span v-else style="color: #ccc;">-</span>
          </template>
        </el-table-column>
        <el-table-column prop="activationExpireTime" label="链接有效期" width="170" />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="360" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleAssignRole(row)">分配角色</el-button>
            <template v-if="row.status === 2">
              <el-button link type="success" @click="handleCopyLink(row)">复制激活链接</el-button>
              <el-button link type="warning" @click="handleResetActivation(row)">重新发送</el-button>
            </template>
            <template v-if="row.status === 1">
              <el-button link type="danger" @click="handleToggleStatus(row, 0)">禁用</el-button>
            </template>
            <template v-if="row.status === 0">
              <el-button link type="success" @click="handleToggleStatus(row, 1)">启用</el-button>
            </template>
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

    <!-- 新增员工对话框 -->
    <el-dialog v-model="showDialog" :title="showResult ? '创建成功' : '新增员工'" width="550px" @closed="showResult = false">
      <!-- 填写表单 -->
      <div v-if="!showResult">
        <el-form :model="form" label-width="110px">
          <el-form-item label="员工姓名" required>
            <el-input v-model="form.name" placeholder="请输入员工真实姓名" maxlength="20" />
          </el-form-item>
          <el-form-item label="手机号" required>
            <el-input v-model="form.phone" placeholder="作为登录账号，务必正确" maxlength="11" />
          </el-form-item>
          <el-form-item label="分配角色" required>
            <el-select v-model="form.roleKey" placeholder="请选择角色" style="width: 100%;">
              <el-option label="运营编辑 — 可管理内容/活动" value="operator" />
              <el-option label="客服主管 — 可处理售后/违规" value="cs_lead" />
              <el-option label="数据分析师 — 仅可查看分析数据" value="analyst" />
              <el-option label="超级管理员 — 全部权限" value="admin" />
            </el-select>
          </el-form-item>
          <el-alert type="info" :closable="false" show-icon>
            创建后系统将生成一次性激活链接，有效期为24小时。<br/>
            员工需在有效期内通过链接设置密码激活账号。
          </el-alert>
        </el-form>
      </div>

      <!-- 创建结果 -->
      <div v-else style="text-align: center; padding: 20px;">
        <el-icon :size="48" color="#67c23a"><CircleCheckFilled /></el-icon>
        <h3 style="margin: 16px 0;">员工账号创建成功</h3>
        <p style="color: #606266;">账号状态：<el-tag type="warning" size="small">待激活</el-tag></p>
        <el-divider />
        <p style="color: #909399; font-size: 13px;">激活链接（复制发送给员工）：</p>
        <div style="display: flex; gap: 8px; margin-top: 8px;">
          <el-input :model-value="createdActivationUrl" readonly style="flex: 1; font-size: 12px;" />
          <el-button type="primary" @click="copyCreatedLink">复制</el-button>
        </div>
        <p style="color: #e6a23c; font-size: 12px; margin-top: 12px;">
          请在24小时内完成激活，过期需重新发送。
        </p>
      </div>

      <template #footer>
        <template v-if="!showResult">
          <el-button @click="showDialog = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit" :loading="submitting">确定创建</el-button>
        </template>
        <template v-else>
          <el-button type="primary" @click="showDialog = false; loadData()">关闭</el-button>
        </template>
      </template>
    </el-dialog>

    <!-- 分配角色对话框 -->
    <el-dialog v-model="showRoleDialog" title="分配角色" width="500px">
      <div style="margin-bottom: 12px; color: #606266;">
        当前员工：<strong>{{ currentStaff?.name }}</strong>（{{ currentStaff?.phone }}）
      </div>
      <el-form label-width="80px" v-loading="roleLoading">
        <el-form-item label="角色">
          <el-select
            v-model="selectedRoleIds"
            multiple
            placeholder="请选择角色"
            style="width: 100%;"
          >
            <el-option
              v-for="r in roleOptions"
              :key="r.id"
              :label="`${r.roleName}（${r.roleKey}）`"
              :value="r.id!"
            />
          </el-select>
        </el-form-item>
        <el-alert type="info" :closable="false" show-icon>
          修改后员工下次登录时生效（Sa-Token 重新登录会刷新角色）。
        </el-alert>
      </el-form>
      <template #footer>
        <el-button @click="showRoleDialog = false">取消</el-button>
        <el-button type="primary" @click="handleRoleSubmit" :loading="roleSubmitting">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getStaffList, createStaff, updateStaffStatus, resetActivation, type StaffVO } from '@/api/admin/staff'
import { getAllRoles, getUserRoleIds, assignUserRoles, type SysRole } from '@/api/admin/role'

const tableData = ref<StaffVO[]>([])
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const showResult = ref(false)
const createdActivationUrl = ref('')

const form = reactive({
  name: '',
  phone: '',
  roleKey: 'operator'
})

const roleIdMap: Record<string, number> = {
  operator: 1, cs_lead: 2, analyst: 3, admin: 5
}

const statusTag = (s: number) => {
  const map: Record<number, string> = { 0: 'danger', 1: 'success', 2: 'warning' }
  return map[s] || 'info'
}
const statusLabel = (s: number) => {
  const map: Record<number, string> = { 0: '禁用', 1: '正常', 2: '待激活' }
  return map[s] || '未知'
}
const activationUrl = (row: StaffVO) => {
  const origin = window.location.origin
  return `${origin}/activate?token=${row.activationToken}&phone=${row.phone}`
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getStaffList({
      page: pagination.page,
      size: pagination.size,
      keyword: searchKeyword.value || undefined
    })
    const data = (res as any)?.data
    if (data?.records) {
      tableData.value = data.records
      total.value = data.total || 0
    }
  } catch (e) {
    console.error('加载员工列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { pagination.page = 1; loadData() }

const handleAdd = () => {
  Object.assign(form, { name: '', phone: '', roleKey: 'operator' })
  showResult.value = false
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.name || !form.phone) {
    ElMessage.warning('请填写姓名和手机号')
    return
  }
  if (!/^1[3-9]\d{9}$/.test(form.phone)) {
    ElMessage.warning('手机号格式不正确')
    return
  }
  submitting.value = true
  try {
    const res = await createStaff({
      name: form.name,
      phone: form.phone,
      roleId: roleIdMap[form.roleKey] || 1,
      roleKey: form.roleKey
    })
    const data = (res as any)?.data
    if (data) {
      const origin = window.location.origin
      createdActivationUrl.value = `${origin}/activate?token=${data.activationToken}&phone=${form.phone}`
    }
    showResult.value = true
  } catch (e) {
    console.error('创建员工失败:', e)
  } finally {
    submitting.value = false
  }
}

const copyCreatedLink = () => {
  navigator.clipboard.writeText(createdActivationUrl.value)
    .then(() => ElMessage.success('激活链接已复制到剪贴板'))
    .catch(() => ElMessage.warning('复制失败，请手动复制'))
}

const handleCopyLink = (row: StaffVO) => {
  navigator.clipboard.writeText(activationUrl(row))
    .then(() => ElMessage.success('激活链接已复制'))
    .catch(() => ElMessage.warning('复制失败'))
}

const handleResetActivation = async (row: StaffVO) => {
  try {
    await ElMessageBox.confirm(
      `确定重新生成「${row.name}」的激活链接吗？旧的链接将失效。`,
      '重置激活', { type: 'warning' }
    )
    const res = await resetActivation(row.id)
    const data = (res as any)?.data
    if (data) {
      const origin = window.location.origin
      const newUrl = `${origin}/activate?token=${data.activationToken}&phone=${row.phone}`
      navigator.clipboard.writeText(newUrl)
        .then(() => ElMessage.success('新链接已生成并复制'))
        .catch(() => ElMessage.success('新链接已生成'))
      loadData()
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

const handleToggleStatus = async (row: StaffVO, newStatus: number) => {
  const action = newStatus === 0 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}员工「${row.name}」吗？`, '提示', { type: 'warning' })
    await updateStaffStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

// ===== 分配角色相关 =====
const showRoleDialog = ref(false)
const roleLoading = ref(false)
const roleSubmitting = ref(false)
const currentStaff = ref<StaffVO | null>(null)
const roleOptions = ref<SysRole[]>([])
const selectedRoleIds = ref<number[]>([])

const loadRoleOptions = async () => {
  try {
    const res = await getAllRoles()
    roleOptions.value = (res as any)?.data || []
  } catch (e) {
    console.error('加载角色列表失败:', e)
  }
}

const handleAssignRole = async (row: StaffVO) => {
  currentStaff.value = row
  showRoleDialog.value = true
  roleLoading.value = true
  selectedRoleIds.value = []
  try {
    if (roleOptions.value.length === 0) {
      await loadRoleOptions()
    }
    const res = await getUserRoleIds(row.id)
    selectedRoleIds.value = (res as any)?.data || []
  } catch (e) {
    console.error('加载员工角色失败:', e)
  } finally {
    roleLoading.value = false
  }
}

const handleRoleSubmit = async () => {
  if (!currentStaff.value?.id) return
  roleSubmitting.value = true
  try {
    await assignUserRoles(currentStaff.value.id, selectedRoleIds.value)
    ElMessage.success('角色分配成功')
    showRoleDialog.value = false
    loadData()
  } catch (e) {
    console.error('角色分配失败:', e)
  } finally {
    roleSubmitting.value = false
  }
}

onMounted(() => {
  loadData()
  loadRoleOptions()
})
</script>

<style scoped>
.toolbar { margin-bottom: 16px; }
.pagination { margin-top: 15px; display: flex; justify-content: flex-end; }
</style>
