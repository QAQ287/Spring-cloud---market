<template>
  <div class="product-list-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>商品列表</span>
          <div>
            <el-input v-model="searchForm.name" placeholder="搜索商品名称" style="width: 200px; margin-right: 10px;" clearable @clear="loadProducts" />
            <el-select v-model="searchForm.status" placeholder="商品状态" clearable style="width: 130px; margin-right: 10px;">
              <el-option label="上架" :value="1" />
              <el-option label="下架" :value="0" />
              <el-option label="审核中" :value="2" />
            </el-select>
            <el-button type="primary" @click="loadProducts">查询</el-button>
            <el-button @click="resetSearch">重置</el-button>
          </div>
        </div>
      </template>

      <el-table :data="products" border stripe v-loading="loading" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="50" />
        <el-table-column label="商品图片" width="90">
          <template #default="{ row }">
            <el-image :src="row.mainImage || (row.mainImages?.[0])" style="width: 60px; height: 60px;" fit="cover" preview-teleported />
          </template>
        </el-table-column>
        <el-table-column prop="id" label="商品ID" width="80" />
        <el-table-column prop="name" label="商品名称" min-width="200" show-overflow-tooltip />
        <el-table-column label="价格" width="110" align="right">
          <template #default="{ row }">
            <div>
              <span class="price-current">¥{{ row.price }}</span>
              <span v-if="row.marketPrice" class="price-market">¥{{ row.marketPrice }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="sales" label="销量" width="80" align="center" />
        <el-table-column prop="totalStock" label="库存" width="80" align="center">
          <template #default="{ row }">
            <span :class="{ 'stock-low': row.totalStock <= (row.warningStock || 10), 'stock-out': row.totalStock === 0 }">
              {{ row.totalStock }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort" label="排序" width="70" align="center" />
        <el-table-column prop="createTime" label="创建时间" width="160" />
        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="$router.push(`/merchant/product/edit/${row.id}`)">编辑</el-button>
            <el-button v-if="row.status !== 1" link type="success" size="small" @click="handleShelf(row, 1)">上架</el-button>
            <el-button v-if="row.status === 1" link type="warning" size="small" @click="handleShelf(row, 0)">下架</el-button>
            <el-dropdown @command="(cmd: string) => handleRowAction(cmd, row)">
              <el-button link type="info" size="small">更多<el-icon><ArrowDown /></el-icon></el-button>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item command="sku">SKU管理</el-dropdown-item>
                  <el-dropdown-item command="stock">调整库存</el-dropdown-item>
                  <el-dropdown-item command="copy">复制商品</el-dropdown-item>
                  <el-dropdown-item command="delete" divided>删除</el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
        </el-table-column>
      </el-table>

      <div class="table-footer">
        <div class="batch-actions">
          <el-button :disabled="selectedIds.length === 0" @click="handleBatchShelf(1)">批量上架</el-button>
          <el-button :disabled="selectedIds.length === 0" @click="handleBatchShelf(0)">批量下架</el-button>
          <el-button :disabled="selectedIds.length === 0" @click="handleBatchDelete" type="danger" plain>批量删除</el-button>
        </div>
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          @current-change="loadProducts"
          layout="total, sizes, prev, pager, next, jumper"
        />
      </div>
    </el-card>

    <!-- 库存调整 -->
    <el-dialog v-model="stockDialogVisible" title="快速调整库存" width="400px">
      <el-form label-width="80px">
        <el-form-item label="商品">
          <span>{{ stockEditProduct?.name }}</span>
        </el-form-item>
        <el-form-item label="当前库存">{{ stockEditProduct?.totalStock }}</el-form-item>
        <el-form-item label="新库存">
          <el-input-number v-model="newStock" :min="0" style="width: 200px;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="stockDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmStockQuickEdit">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMerchantProductList, toggleProductStatus, updateProduct, updateProductStock, deleteProduct } from '@/api/merchant'

const router = useRouter()

const loading = ref(false)
const products = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selectedIds = ref<number[]>([])

const searchForm = reactive({ name: '', status: '' })

const stockDialogVisible = ref(false)
const stockEditProduct = ref<any>(null)
const newStock = ref(0)

onMounted(() => {
  loadProducts()
})

const loadProducts = async () => {
  loading.value = true
  try {
    const params: any = { page: currentPage.value, size: pageSize.value }
    if (searchForm.name) params.keyword = searchForm.name
    if (searchForm.status !== '' && searchForm.status !== null) params.status = searchForm.status
    const res = await getMerchantProductList(params)
    products.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const resetSearch = () => {
  searchForm.name = ''
  searchForm.status = ''
  loadProducts()
}

const statusTag = (s: number) => {
  const m: Record<number, string> = { 0: 'info', 1: 'success', 2: 'warning' }
  return m[s] || ''
}

const statusText = (s: number) => {
  const m: Record<number, string> = { 0: '下架', 1: '上架', 2: '审核中' }
  return m[s] || '未知'
}

const handleSelectionChange = (rows: any[]) => {
  selectedIds.value = rows.map(r => r.id)
}

const handleShelf = async (row: any, status: number) => {
  try {
    await ElMessageBox.confirm(`确定要${status === 1 ? '上架' : '下架'}「${row.name}」吗？`, '提示')
    await toggleProductStatus(row.id, status)
    ElMessage.success(status === 1 ? '已上架' : '已下架')
    loadProducts()
  } catch (e: any) {
    if (e !== 'cancel' && e?.data) ElMessage.error(e.data.msg || '操作失败')
  }
}

const handleRowAction = (cmd: string, row: any) => {
  if (cmd === 'sku') {
    router.push('/merchant/product/sku')
  } else if (cmd === 'stock') {
    stockEditProduct.value = row
    newStock.value = row.totalStock
    stockDialogVisible.value = true
  } else if (cmd === 'copy') {
    ElMessage.info('复制商品功能开发中')
  } else if (cmd === 'delete') {
    handleDelete(row)
  }
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除「${row.name}」吗？删除后不可恢复`, '警告', {
      type: 'warning',
      confirmButtonText: '确认删除',
      confirmButtonClass: 'el-button--danger'
    })
    await deleteProduct(row.id)
    ElMessage.success('删除成功')
    loadProducts()
  } catch (e: any) {
    if (e !== 'cancel' && e?.data) ElMessage.error(e.data.msg || '操作失败')
  }
}

const confirmStockQuickEdit = async () => {
  try {
    if (stockEditProduct.value?.id && newStock.value >= 0) {
      await updateProductStock(stockEditProduct.value.id, newStock.value)
      ElMessage.success('库存已更新')
      stockDialogVisible.value = false
      loadProducts()
    }
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '更新失败')
  }
}

const batchAction = async (ids: number[], action: 'shelf' | 'unshelf' | 'delete') => {
  if (ids.length === 0) return
  const statusMap = { shelf: 1, unshelf: 0 }
  try {
    if (action === 'delete') {
      await ElMessageBox.confirm(`确定要删除选中的 ${ids.length} 个商品吗？`, '批量删除', { type: 'warning' })
      for (const id of ids) {
        await deleteProduct(id)
      }
    } else {
      for (const id of ids) {
        await toggleProductStatus(id, statusMap[action])
      }
    }
    ElMessage.success('批量操作成功')
    loadProducts()
  } catch (e: any) {
    if (e !== 'cancel' && e?.data) ElMessage.error(e.data.msg || '操作失败')
  }
}

const handleBatchShelf = (status: number) => {
  batchAction(selectedIds.value, status === 1 ? 'shelf' : 'unshelf')
}

const handleBatchDelete = () => {
  batchAction(selectedIds.value, 'delete')
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.price-current {
  font-weight: 600;
  color: #f56c6c;
  font-size: 14px;
}

.price-market {
  font-size: 12px;
  color: #999;
  text-decoration: line-through;
  margin-left: 6px;
}

.stock-low {
  color: #e6a23c;
  font-weight: 600;
}

.stock-out {
  color: #f56c6c;
  font-weight: 600;
}

.table-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 16px;
}

.batch-actions {
  display: flex;
  gap: 8px;
}
</style>
