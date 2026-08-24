<template>
  <div class="menu-management">
    <el-card>
      <div class="toolbar">
        <el-button type="primary" @click="handleAdd">
          <el-icon><Plus /></el-icon> 新增菜单
        </el-button>
      </div>
      <el-table :data="menuData" border stripe row-key="id" v-loading="loading">
        <el-table-column prop="menuName" label="菜单名称" min-width="180" />
        <el-table-column prop="path" label="路由路径" min-width="180" />
        <el-table-column prop="component" label="组件路径" min-width="180" />
        <el-table-column prop="perms" label="权限标识" width="150" />
        <el-table-column prop="icon" label="图标" width="100" />
        <el-table-column prop="sort" label="排序" width="80" />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="row.menuType === 0 ? '' : row.menuType === 1 ? 'success' : 'warning'">
              {{ row.menuType === 0 ? '目录' : row.menuType === 1 ? '菜单' : '按钮' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'">
              {{ row.status === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="showDialog" :title="dialogTitle" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="上级菜单">
          <el-tree-select v-model="form.parentId" :data="menuTree" :props="{ label: 'label', value: 'id' }" clearable placeholder="请选择上级菜单" check-strictly />
        </el-form-item>
        <el-form-item label="菜单类型">
          <el-radio-group v-model="form.menuType">
            <el-radio :value="0">目录</el-radio>
            <el-radio :value="1">菜单</el-radio>
            <el-radio :value="2">按钮</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="菜单名称" required>
          <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
        </el-form-item>
        <el-form-item label="路由路径">
          <el-input v-model="form.path" placeholder="请输入路由路径，如：/admin/role" />
        </el-form-item>
        <el-form-item label="组件路径">
          <el-input v-model="form.component" placeholder="如：admin/RoleManagement" />
        </el-form-item>
        <el-form-item label="权限标识">
          <el-input v-model="form.perms" placeholder="如：admin:role:list" />
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="请输入图标名称" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">显示</el-radio>
            <el-radio :value="0">隐藏</el-radio>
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
import { getMenuList, createMenu, updateMenu, deleteMenu, type SysMenu } from '@/api/admin/menu'

const flatMenus = ref<SysMenu[]>([])
const loading = ref(false)
const submitting = ref(false)

const showDialog = ref(false)
const dialogTitle = ref('新增菜单')
const form = reactive({
  id: null as number | null,
  parentId: 0,
  menuType: 1,
  menuName: '',
  path: '',
  component: '',
  perms: '',
  icon: '',
  sort: 0,
  visible: 1,
  status: 1
})

// 构建树形结构用于表格和上级菜单选择
const menuData = computed(() => buildTree(flatMenus.value))

const menuTree = computed(() => {
  const rootNode = { id: 0, label: '根菜单（无上级）', children: [] as any[] }
  const children = flatMenus.value
    .filter(m => m.parentId === 0 && m.menuType !== 2)
    .map(m => toTreeNode(m))
  rootNode.children = children
  return [rootNode]
})

function toTreeNode(m: SysMenu): any {
  const children = flatMenus.value
    .filter(c => c.parentId === m.id && c.menuType !== 2)
    .map(c => toTreeNode(c))
  return { id: m.id, label: m.menuName, children }
}

function buildTree(list: SysMenu[], parentId = 0): SysMenu[] {
  return list
    .filter(m => m.parentId === parentId)
    .map(m => ({ ...m, children: buildTree(list, m.id) }))
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getMenuList()
    const data = (res as any)?.data
    flatMenus.value = Array.isArray(data) ? data : []
  } catch (e) {
    console.error('加载菜单列表失败:', e)
  } finally {
    loading.value = false
  }
}

const handleAdd = () => {
  dialogTitle.value = '新增菜单'
  Object.assign(form, {
    id: null, parentId: 0, menuType: 1, menuName: '', path: '',
    component: '', perms: '', icon: '', sort: 0, visible: 1, status: 1
  })
  showDialog.value = true
}

const handleEdit = (row: SysMenu) => {
  dialogTitle.value = '编辑菜单'
  Object.assign(form, {
    id: row.id,
    parentId: row.parentId || 0,
    menuType: row.menuType ?? 1,
    menuName: row.menuName,
    path: row.path || '',
    component: row.component || '',
    perms: row.perms || '',
    icon: row.icon || '',
    sort: row.sort || 0,
    visible: row.visible ?? 1,
    status: row.status ?? 1
  })
  showDialog.value = true
}

const handleSubmit = async () => {
  if (!form.menuName) {
    ElMessage.warning('请填写菜单名称')
    return
  }
  submitting.value = true
  try {
    const payload: any = { ...form }
    if (!payload.path) payload.path = ''
    if (!payload.perms) payload.perms = ''
    if (form.id) {
      await updateMenu(payload)
    } else {
      await createMenu(payload)
    }
    ElMessage.success('保存成功')
    showDialog.value = false
    loadData()
  } catch (e) {
    console.error('保存菜单失败:', e)
  } finally {
    submitting.value = false
  }
}

const handleDelete = async (row: SysMenu) => {
  try {
    await ElMessageBox.confirm(`确定要删除菜单「${row.menuName}」吗？`, '提示', { type: 'warning' })
    await deleteMenu(row.id!)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    if (e !== 'cancel') console.error('删除菜单失败:', e)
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
</style>
