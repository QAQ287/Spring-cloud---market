<template>
  <div class="role-management">
    <el-card>
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增角色
        </el-button>
      </div>

      <el-table :data="tableData" border stripe v-loading="loading">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="roleName" label="角色名称" width="150" />
        <el-table-column prop="roleKey" label="角色标识" width="150" />
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="200" />
        <el-table-column prop="createTime" label="创建时间" width="180" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="success" @click="handleAssignPerm(row)">分配权限</el-button>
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
    <el-dialog v-model="showDialog" :title="dialogTitle" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="角色名称" required>
          <el-input v-model="form.roleName" placeholder="请输入角色名称" />
        </el-form-item>
        <el-form-item label="角色标识" required>
          <el-input v-model="form.roleKey" placeholder="请输入角色标识，如：admin" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">禁用</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit" :loading="submitting">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配权限对话框 -->
    <el-dialog v-model="showPermDialog" title="分配权限" width="600px">
      <div style="margin-bottom: 12px; color: #606266;">
        当前角色：<strong>{{ currentRole?.roleName }}</strong>（{{ currentRole?.roleKey }}）
      </div>
      <el-tree
        ref="permTreeRef"
        :data="permTreeData"
        :props="{ label: 'permissionName', children: 'children' }"
        node-key="id"
        show-checkbox
        :default-checked-keys="checkedPermIds"
        check-strictly
        v-loading="permLoading"
        style="max-height: 400px; overflow-y: auto;"
      >
        <template #default="{ data }">
          <span>
            {{ data.permissionName }}
            <el-tag size="small" :type="data.type === 1 ? 'primary' : 'info'" style="margin-left: 8px;">
              {{ data.type === 1 ? '菜单' : '按钮' }}
            </el-tag>
            <span style="margin-left: 8px; color: #909399; font-size: 12px;">{{ data.permissionCode }}</span>
          </span>
        </template>
      </el-tree>
      <template #footer>
        <el-button @click="showPermDialog = false">取消</el-button>
        <el-button type="primary" @click="handlePermSubmit" :loading="permSubmitting">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getRoleList, createRole, updateRole, deleteRole,
  getPermissionList, getRolePermissionIds, assignRolePermissions,
  type SysRole, type SysPermission
} from '@/api/admin/role'

const tableData = ref<SysRole[]>([])
const loading = ref(false)
const submitting = ref(false)
const total = ref(0)
const pagination = reactive({ page: 1, size: 10 })

const showDialog = ref(false)
const dialogTitle = ref('新增角色')
const form = reactive({
  id: null as number | null,
  roleName: '',
  roleKey: '',
  sort: 0,
  status: 1,
  remark: ''
})

// ===== 分配权限相关 =====
const showPermDialog = ref(false)
const permLoading = ref(false)
const permSubmitting = ref(false)
const currentRole = ref<SysRole | null>(null)
const permTreeRef = ref()
const permTreeData = ref<any[]>([])
const checkedPermIds = ref<number[]>([])

/** 把扁平权限列表构造成树 */
const buildPermTree = (list: SysPermission[]): any[] => {
  const map = new Map<number, any>()
  const roots: any[] = []
  list.forEach(item => {
    map.set(item.id, { ...item, children: [] })
  })
  list.forEach(item => {
    const node = map.get(item.id)!
    if (item.parentId && map.has(item.parentId)) {
      map.get(item.parentId)!.children.push(node)
    } else {
      roots.push(node)
    }
  })
  return roots
}

const handleAssignPerm = async (row: SysRole) => {
  currentRole.value = row
  showPermDialog.value = true
  permLoading.value = true
  checkedPermIds.value = []
  try {
    // 并行加载权限点列表 + 当前角色已分配的权限ID
    const [permRes, checkedRes] = await Promise.all([
      getPermissionList(),
      getRolePermissionIds(row.id!)
    ])
    const permList = (permRes as any).data || []
    permTreeData.value = buildPermTree(permList)
    checkedPermIds.value = (checkedRes as any).data || []
  } catch (e) {
    console.error('加载权限数据失败:', e)
  } finally {
    permLoading.value = false
  }
}

const handlePermSubmit = async () => {
  if (!currentRole.value?.id) return
  // check-strictly 模式下 getCheckedKeys 只返回选中（不含半选父节点）
  const checkedKeys = permTreeRef.value?.getCheckedKeys() || []
  permSubmitting.value = true
  try {
    await assignRolePermissions(currentRole.value.id, checkedKeys)
    ElMessage.success('权限分配成功')
    showPermDialog.value = false
  } catch (e) {
    console.error('权限分配失败:', e)
  } finally {
    permSubmitting.value = false
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getRoleList({ page: pagination.page, size: pagination.size })
    const data = (res as any).data
    if (data?.records) {
      tableData.value = data.records
      total.value = data.total || 0
    } else if (Array.isArray(data)) {
      tableData.value = data
      total.value = data.length
    }
  } catch (e) {
    console.error('加载角色列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  dialogTitle.value = '新增角色'
  Object.assign(form, { id: null, roleName: '', roleKey: '', sort: 0, status: 1, remark: '' })
  showDialog.value = true
}

const handleEdit = (row: SysRole) => {
  dialogTitle.value = '编辑角色'
  Object.assign(form, {
    id: row.id,
    roleName: row.roleName,
    roleKey: row.roleKey,
    sort: row.sort || 0,
    status: row.status,
    remark: row.remark || ''
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.roleName || !form.roleKey) {
    ElMessage.warning('请填写必填项')
    return
  }
  submitting.value = true
  try {
    if (form.id) {
      await updateRole(form as any)
    } else {
      await createRole(form as any)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存角色失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row: SysRole) => {
  try {
    await ElMessageBox.confirm(`确定要删除角色「${row.roleName}」吗？`, '提示', { type: 'warning' })
    await deleteRole(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除角色失败:', e)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.toolbar {
  margin-bottom: 15px;
}
.pagination {
  margin-top: 15px;
  display: flex;
  justify-content: flex-end;
}
</style>
