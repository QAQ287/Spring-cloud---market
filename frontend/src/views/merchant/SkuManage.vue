<template>
  <div class="sku-manage">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>SKU / 库存管理</span>
          <div>
            <el-input v-model="searchKeyword" placeholder="搜索商品名称或SKU编码" style="width: 260px; margin-right: 12px;" clearable @clear="loadProducts" @keyup.enter="loadProducts" />
            <el-button type="primary" @click="loadProducts">搜索</el-button>
            <el-button @click="showBatchStockDialog = true">批量调整库存</el-button>
          </div>
        </div>
      </template>

      <el-tabs v-model="activeTab" @tab-click="loadProducts">
        <el-tab-pane label="全部商品" name="all" />
        <el-tab-pane label="库存不足" name="low" />
        <el-tab-pane label="已售罄" name="out" />
      </el-tabs>

      <el-table :data="products" border v-loading="loading" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" />
        <el-table-column label="商品信息" min-width="220">
          <template #default="{ row }">
            <div class="product-info">
              <el-image :src="row.mainImage" style="width:50px;height:50px;" fit="cover" />
              <div class="product-detail">
                <span class="product-name">{{ row.name }}</span>
                <span class="product-id">ID: {{ row.id }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="price" label="售价" width="100">
          <template #default="{ row }">¥{{ row.price }}</template>
        </el-table-column>
        <el-table-column label="总库存" width="100" prop="totalStock">
          <template #default="{ row }">
            <span :class="{ 'stock-low': row.totalStock <= row.warningStock, 'stock-out': row.totalStock === 0 }">
              {{ row.totalStock }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="showSkuManager(row)">SKU管理</el-button>
            <el-button link type="success" size="small" @click="openStockDetail(row)">库存明细</el-button>
            <el-button link type="warning" size="small" @click="openWarningSet(row)">预警</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        @current-change="loadProducts"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 16px; justify-content: flex-end;"
      />
    </el-card>

    <!-- SKU管理抽屉：只管理规格类型，不包含库存 -->
    <el-drawer v-model="skuDrawerVisible" title="SKU 管理（规格类型）" size="650px">
      <div class="sku-drawer-header">
        <span>商品: {{ currentProduct?.name }}</span>
        <el-button type="primary" size="small" @click="addSkuRow">添加规格</el-button>
      </div>

      <el-table :data="skuList" border size="small">
        <el-table-column label="规格名" width="140">
          <template #default="{ row }">
            <el-input v-model="row.specName" size="small" placeholder="如: 红色-大码" />
          </template>
        </el-table-column>
        <el-table-column label="SKU编码" width="140">
          <template #default="{ row }">
            <el-input v-model="row.skuCode" size="small" placeholder="编码" />
          </template>
        </el-table-column>
        <el-table-column label="价格" width="120">
          <template #default="{ row }">
            <el-input-number v-model="row.price" :min="0" :precision="2" size="small" style="width:100%;" />
          </template>
        </el-table-column>
        <el-table-column label="图片" min-width="220">
          <template #default="{ row }">
            <div class="sku-img-cell">
              <el-image v-if="row.image" :src="row.image" style="width:36px;height:36px;" fit="cover" />
              <el-button size="small" @click="triggerSkuImageUpload(row)">
                <el-icon><Upload /></el-icon> {{ row.image ? '更换' : '上传' }}
              </el-button>
              <input type="file" accept="image/*" style="display:none;" :ref="(el:any) => setSkuImageInput(el, row)" @change="(e:Event) => handleSkuImageUpload(e, row)" />
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="60">
          <template #default="{ $index }">
            <el-button type="danger" link size="small" @click="skuList.splice($index, 1)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="drawer-footer">
        <el-button @click="skuDrawerVisible = false">取消</el-button>
        <el-button type="primary" :loading="skuSaving" @click="saveSku">保存SKU</el-button>
      </div>
    </el-drawer>

    <!-- 库存明细弹窗：按SKU逐个显示和修改库存 -->
    <el-dialog v-model="stockDetailVisible" title="库存明细 - 按SKU管理" width="550px">
      <div class="stock-detail-header">
        <span>商品: {{ currentProduct?.name }}</span>
        <span class="stock-total">总库存: {{ stockDetailTotal }}</span>
      </div>
      <el-table :data="stockDetailList" border size="small">
        <el-table-column label="规格" width="140">
          <template #default="{ row }">{{ row.specName || row.specValues || '默认' }}</template>
        </el-table-column>
        <el-table-column label="SKU编码" width="120">
          <template #default="{ row }">{{ row.skuCode || '-' }}</template>
        </el-table-column>
        <el-table-column label="当前库存" width="100">
          <template #default="{ row }">{{ row.stock }}</template>
        </el-table-column>
        <el-table-column label="新库存" width="130">
          <template #default="{ row }">
            <el-input-number v-model="row.newStock" :min="0" size="small" style="width:100%;" />
          </template>
        </el-table-column>
        <el-table-column label="变动" width="80">
          <template #default="{ row }">
            <span v-if="row.newStock !== row.stock" :style="{ color: row.newStock > row.stock ? '#67c23a' : '#f56c6c' }">
              {{ row.newStock > row.stock ? '+' : '' }}{{ row.newStock - row.stock }}
            </span>
            <span v-else style="color:#909399;">不变</span>
          </template>
        </el-table-column>
      </el-table>
      <template #footer>
        <el-button @click="stockDetailVisible = false">取消</el-button>
        <el-button type="primary" :loading="stockSaving" @click="confirmStockDetail">保存库存</el-button>
      </template>
    </el-dialog>

    <!-- 库存预警设置 -->
    <el-dialog v-model="warningDialogVisible" title="库存预警设置" width="400px">
      <el-form label-width="100px">
        <el-form-item label="预警阈值">
          <el-input-number v-model="warningForm.threshold" :min="1" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="warningDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmWarning">保存</el-button>
      </template>
    </el-dialog>

    <!-- 批量调整库存 -->
    <el-dialog v-model="showBatchStockDialog" title="批量调整库存" width="500px">
      <el-form label-width="80px">
        <el-form-item label="已选商品">已选择 {{ selectedRows.length }} 个商品</el-form-item>
        <el-form-item label="调整方式">
          <el-radio-group v-model="batchMode">
            <el-radio label="add">统一增加</el-radio>
            <el-radio label="reduce">统一减少</el-radio>
            <el-radio label="set">统一设置为</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="调整数量">
          <el-input-number v-model="batchAmount" :min="0" style="width:200px;" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showBatchStockDialog = false">取消</el-button>
        <el-button type="primary" @click="confirmBatchStock">确认批量调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getMerchantProductList, updateProduct } from '@/api/merchant'
import { getSkuList } from '@/api/product'
import { uploadProductImage } from '@/api/file'
import request from '@/utils/request'

const loading = ref(false)
const products = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const activeTab = ref('all')
const searchKeyword = ref('')

// SKU管理（规格类型）
const skuDrawerVisible = ref(false)
const skuSaving = ref(false)
const currentProduct = ref<any>(null)
const skuList = ref<any[]>([])
const skuImageInputs = new Map<any, HTMLInputElement>()

// 库存明细（按SKU）
const stockDetailVisible = ref(false)
const stockSaving = ref(false)
const stockDetailList = ref<any[]>([])

const stockDetailTotal = computed(() => {
  return stockDetailList.value.reduce((sum: number, sku: any) => sum + (sku.newStock ?? sku.stock), 0)
})

// 批量调整
const selectedRows = ref<any[]>([])
const showBatchStockDialog = ref(false)
const batchMode = ref('add')
const batchAmount = ref(0)

// 预警
const warningDialogVisible = ref(false)
const warningForm = reactive({ productId: 0, threshold: 10 })

onMounted(() => {
  loadProducts()
})

const loadProducts = async () => {
  loading.value = true
  try {
    const params: any = { page: currentPage.value, size: pageSize.value }
    if (searchKeyword.value) params.keyword = searchKeyword.value
    const res = await getMerchantProductList(params)
    let records = res.data?.records || []
    total.value = res.data?.total || 0

    if (activeTab.value === 'low') {
      records = records.filter((p: any) => p.totalStock > 0 && p.totalStock <= (p.warningStock || 10))
    } else if (activeTab.value === 'out') {
      records = records.filter((p: any) => p.totalStock === 0)
    }
    products.value = records
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const handleSelectionChange = (rows: any[]) => { selectedRows.value = rows }

// ============ SKU管理 ============

const showSkuManager = async (product: any) => {
  currentProduct.value = product
  try {
    const res = await getSkuList(product.id)
    skuList.value = res.data || []
    if (skuList.value.length === 0) {
      skuList.value.push({ specName: '默认规格', skuCode: '', price: product.price || 0, stock: 0, image: '', spuId: product.id })
    }
    skuDrawerVisible.value = true
  } catch (e) {
    ElMessage.error('获取SKU失败')
  }
}

const addSkuRow = () => {
  skuList.value.push({ specName: '', skuCode: '', price: 0, stock: 0, image: '', spuId: currentProduct.value?.id })
}

const setSkuImageInput = (el: any, row: any) => {
  if (el) skuImageInputs.set(row, el as HTMLInputElement)
}

const triggerSkuImageUpload = (row: any) => {
  const input = skuImageInputs.get(row)
  input?.click()
}

const handleSkuImageUpload = async (e: Event, row: any) => {
  const input = e.target as HTMLInputElement
  if (!input.files?.length) return
  try {
    const res = await uploadProductImage(input.files[0])
    const url = res.data?.url || res.data
    if (url) {
      row.image = url
      ElMessage.success('SKU图片上传成功')
    }
  } catch (err: any) {
    ElMessage.error(err?.data?.msg || '上传失败')
  } finally {
    input.value = ''
  }
}

const saveSku = async () => {
  skuSaving.value = true
  try {
    // SKU管理只保存规格信息，保留原有库存不变
    await updateProduct({ id: currentProduct.value?.id, skuList: skuList.value })
    ElMessage.success('SKU规格保存成功')
    skuDrawerVisible.value = false
    loadProducts()
  } catch (e) {
    ElMessage.error('保存失败')
  } finally {
    skuSaving.value = false
  }
}

// ============ 库存明细（按SKU） ============

const openStockDetail = async (product: any) => {
  currentProduct.value = product
  try {
    const res = await getSkuList(product.id)
    const skus = (res.data || []).map((sku: any) => ({
      ...sku,
      newStock: sku.stock // 初始值 = 当前库存
    }))
    if (skus.length === 0) {
      ElMessage.warning('该商品没有SKU，请先在SKU管理中创建规格')
      return
    }
    stockDetailList.value = skus
    stockDetailVisible.value = true
  } catch (e) {
    ElMessage.error('获取SKU库存失败')
  }
}

const confirmStockDetail = async () => {
  stockSaving.value = true
  try {
    // 构造需要更新的SKU列表（仅包含id和stock，MyBatis-Plus只更新非null字段）
    const updateList = stockDetailList.value
      .filter((sku: any) => sku.newStock !== sku.stock)
      .map((sku: any) => ({ id: sku.id, stock: sku.newStock }))
    if (updateList.length === 0) {
      stockDetailVisible.value = false
      return
    }
    await updateProduct({ id: currentProduct.value?.id, skuList: updateList })
    ElMessage.success('库存保存成功')
    stockDetailVisible.value = false
    loadProducts()
  } catch (e) {
    ElMessage.error('库存保存失败')
  } finally {
    stockSaving.value = false
  }
}

// ============ 预警设置 ============

const openWarningSet = (product: any) => {
  warningForm.productId = product.id
  warningForm.threshold = product.warningStock || 10
  warningDialogVisible.value = true
}

const confirmWarning = async () => {
  try {
    await updateProduct({ id: warningForm.productId, warningStock: warningForm.threshold })
    ElMessage.success('预警设置已保存')
    warningDialogVisible.value = false
    loadProducts()
  } catch (e) {
    ElMessage.error('设置失败')
  }
}

// ============ 批量调整 ============

const confirmBatchStock = async () => {
  if (selectedRows.value.length === 0) {
    ElMessage.warning('请先选择商品')
    return
  }
  try {
    await request({
      url: '/product/stock/batch-update',
      method: 'post',
      data: { ids: selectedRows.value.map(r => r.id), mode: batchMode.value, amount: batchAmount.value }
    })
    ElMessage.success('批量调整成功')
    showBatchStockDialog.value = false
    loadProducts()
  } catch (e) {
    ElMessage.error('批量调整失败')
  }
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.product-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.product-detail {
  display: flex;
  flex-direction: column;
}

.product-name { font-weight: 500; }
.product-id { font-size: 12px; color: #999; }

.stock-low { color: #e6a23c; font-weight: 600; }
.stock-out { color: #f56c6c; font-weight: 600; }

.sku-drawer-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.sku-img-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.drawer-footer {
  text-align: center;
  padding-top: 20px;
}

.stock-detail-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
  font-weight: 500;
}

.stock-total {
  color: #409eff;
  font-size: 14px;
}
</style>
