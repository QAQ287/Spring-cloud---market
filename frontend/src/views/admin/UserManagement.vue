<template>
  <div class="user-management">
    <el-card>
      <div class="toolbar">
        <el-input v-model="searchKeyword" placeholder="搜索用户名/手机号" style="width: 260px; margin-right: 12px;" clearable @keyup.enter="handleSearch" />
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增用户
        </el-button>
      </div>
      <el-table :data="users" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="username" label="用户名" width="150" />
        <el-table-column prop="nickname" label="昵称" width="150" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column label="用户类型" width="100">
          <template #default="{ row }">
            <el-tag>{{ row.userType === 1 ? '商家' : row.userType === 2 ? '管理员' : '普通用户' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'">{{ row.status === 1 ? '正常' : '禁用' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="level" label="等级" width="80" />
        <el-table-column prop="points" label="积分" width="80" />
        <el-table-column prop="createTime" label="注册时间" width="180" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link :type="row.status === 1 ? 'danger' : 'success'" @click="handleToggleStatus(row)">
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="warning" @click="handlePenalty(row)">处罚</el-button>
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
          @current-change="loadUsers"
          @size-change="loadUsers"
        />
      </div>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showDialog" :title="dialogTitle" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="用户名" required>
          <el-input v-model="form.username" placeholder="请输入用户名" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item label="密码" :required="!form.id">
          <el-input v-model="form.password" placeholder="请输入密码（留空不修改）" type="password" show-password />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" placeholder="请输入昵称" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" placeholder="请输入邮箱" />
        </el-form-item>
        <el-form-item label="用户类型">
          <el-radio-group v-model="form.userType">
            <el-radio :value="0">普通用户</el-radio>
            <el-radio :value="1">商家</el-radio>
            <el-radio :value="2">管理员</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 处罚对话框 -->
    <el-dialog v-model="showPenaltyDialog" title="用户处罚" width="500px">
      <el-form :model="penaltyForm" label-width="120px">
        <el-form-item label="处罚用户">
          <span>{{ penaltyForm.username }}</span>
        </el-form-item>
        <el-form-item label="禁止评论">
          <el-switch v-model="penaltyForm.commentBanned" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="禁止下单">
          <el-switch v-model="penaltyForm.orderBanned" :active-value="1" :inactive-value="0" />
        </el-form-item>
        <el-form-item label="购买金额上限">
          <el-input-number v-model="penaltyForm.purchaseLimit" :min="0" placeholder="0表示不限制" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showPenaltyDialog = false">取消</el-button>
        <el-button type="warning" @click="handlePenaltySubmit" :loading="penaltySubmitting">确认处罚</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getUserList, createUser, updateUser, updateUserStatus, applyPenalty, type UserVO, type UserCreateDTO } from '@/api/admin/user-manage'

const loading = ref(false)
const submitting = ref(false)
const penaltySubmitting = ref(false)
const searchKeyword = ref('')
const users = ref<UserVO[]>([])
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const dialogTitle = ref('新增用户')
const form = reactive({
  id: null as number | null,
  username: '',
  password: '',
  nickname: '',
  phone: '',
  email: '',
  userType: 0,
  status: 1
})

const showPenaltyDialog = ref(false)
const penaltyForm = reactive({
  userId: null as number | null,
  username: '',
  commentBanned: 0,
  orderBanned: 0,
  purchaseLimit: null as number | null
})

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await getUserList({ page: pagination.page, size: pagination.size, keyword: searchKeyword.value || undefined })
    const data = (res as any)?.data
    if (data?.records) {
      users.value = data.records
      total.value = data.total || 0
    }
  } catch (e) {
    console.error('加载用户列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.page = 1
  loadUsers()
}

const handleAdd = () => {
  dialogTitle.value = '新增用户'
  Object.assign(form, { id: null, username: '', password: '', nickname: '', phone: '', email: '', userType: 0, status: 1 })
  showDialog.value = true
}

const handleEdit = (row: UserVO) => {
  dialogTitle.value = '编辑用户'
  Object.assign(form, {
    id: row.id,
    username: row.username,
    password: '',
    nickname: row.nickname || '',
    phone: row.phone || '',
    email: row.email || '',
    userType: row.userType,
    status: row.status
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.username) {
    ElMessage.warning('请填写用户名')
    return
  }
  if (!form.id && !form.password) {
    ElMessage.warning('请输入密码')
    return
  }
  submitting.value = true
  try {
    const payload: any = { ...form }
    if (!payload.password) delete payload.password
    if (form.id) {
      await updateUser(form.id, payload)
    } else {
      await createUser(payload as UserCreateDTO)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadUsers()
  } catch (e) {
    console.error('保存用户失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleToggleStatus = async (row: UserVO) => {
  const action = row.status === 1 ? '禁用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}用户「${row.username}」吗？`, '提示', { type: 'warning' })
    const newStatus = row.status === 1 ? 0 : 1
    await updateUserStatus(row.id, newStatus)
    ElMessage.success(`${action}成功`)
    loadUsers()
  } catch (e) {
    if (e !== 'cancel') console.error(e)
  }
}

const handlePenalty = (row: UserVO) => {
  Object.assign(penaltyForm, {
    userId: row.id,
    username: row.username,
    commentBanned: row.commentBanned || 0,
    orderBanned: row.orderBanned || 0,
    purchaseLimit: row.purchaseLimit || null
  })
  showPenaltyDialog.value = true
}

const handlePenaltySubmit = async () => {
  if (!penaltyForm.userId) return
  penaltySubmitting.value = true
  try {
    await applyPenalty(penaltyForm.userId, {
      commentBanned: penaltyForm.commentBanned,
      orderBanned: penaltyForm.orderBanned,
      purchaseLimit: penaltyForm.purchaseLimit || undefined
    })
    ElMessage.success('处罚已生效')
    showPenaltyDialog.value = false
    loadUsers()
  } catch (e) {
    console.error('处罚失败:', e)
  } finally {
    penaltySubmitting.value = false
  }
}

onMounted(() => {
  loadUsers()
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
