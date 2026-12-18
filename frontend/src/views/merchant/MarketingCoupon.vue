<template>
  <div class="marketing-page">
    <el-card>
      <template #header>
        <div class="card-header">
          <span>{{ pageTitle }}</span>
          <el-button type="primary" size="small" @click="openCreateDialog">
            <el-icon><Plus /></el-icon> 新增{{ pageTitle }}
          </el-button>
        </div>
      </template>

      <el-table :data="dataList" border v-loading="loading">
        <!-- 通用列 -->
        <el-table-column prop="name" label="活动名称" min-width="160" show-overflow-tooltip />
        <el-table-column label="活动时间" width="240">
          <template #default="{ row }">
            <span class="time-range">{{ row.startTime }} ~ {{ row.endTime }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="activityStatusTag(row)" size="small">{{ activityStatusText(row) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
            <el-button v-if="row.status === 1" link type="warning" size="small" @click="toggleStatus(row, 0)">停用</el-button>
            <el-button v-if="row.status === 0" link type="success" size="small" @click="toggleStatus(row, 1)">启用</el-button>
            <el-button link type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="currentPage"
        v-model:page-size="pageSize"
        :total="total"
        @current-change="loadData"
        layout="total, sizes, prev, pager, next"
        style="margin-top: 16px; justify-content: flex-end;"
      />
    </el-card>

    <!-- 创建/编辑对话框 -->
    <el-dialog v-model="formDialogVisible" :title="editId ? '编辑' + pageTitle : '新增' + pageTitle" width="650px" @closed="resetForm">
      <el-form ref="formRef" :model="form" label-width="100px">
        <el-form-item label="活动名称" required>
          <el-input v-model="form.name" placeholder="请输入活动名称" maxlength="50" />
        </el-form-item>
        <el-form-item label="活动时间" required>
          <el-date-picker
            v-model="form.activityTime"
            type="datetimerange"
            range-separator="至"
            start-placeholder="开始时间"
            end-placeholder="结束时间"
            format="YYYY-MM-DD HH:mm:ss"
            value-format="YYYY-MM-DD HH:mm:ss"
            style="width: 100%;"
          />
        </el-form-item>

        <!-- 优惠券特有字段 -->
        <template v-if="pageType === 'coupon'">
          <el-form-item label="优惠类型">
            <el-radio-group v-model="form.couponType">
              <el-radio label="discount">打折</el-radio>
              <el-radio label="reduce">满减</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item :label="form.couponType === 'discount' ? '折扣' : '减免金额'">
                <el-input-number v-model="form.value" :min="0" :precision="form.couponType === 'discount' ? 1 : 2" style="width: 100%;">
                  <template #suffix>{{ form.couponType === 'discount' ? '折' : '元' }}</template>
                </el-input-number>
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="使用门槛">
                <el-input-number v-model="form.threshold" :min="0" :precision="2" style="width: 100%;">
                  <template #suffix>元</template>
                </el-input-number>
              </el-form-item>
            </el-col>
          </el-row>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="发放总量">
                <el-input-number v-model="form.totalCount" :min="1" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="每人限领">
                <el-input-number v-model="form.limitPerUser" :min="1" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 满减活动特有字段 -->
        <template v-if="pageType === 'full-reduction'">
          <el-form-item label="满减规则">
            <div class="rule-list">
              <div v-for="(rule, idx) in form.rules" :key="idx" class="rule-item">
                <span>满</span>
                <el-input-number v-model="rule.full" :min="0" :precision="2" size="small" style="width:130px;" />
                <span>减</span>
                <el-input-number v-model="rule.reduce" :min="0" :precision="2" size="small" style="width:130px;" />
                <el-button type="danger" link size="small" @click="form.rules.splice(idx, 1)">删除</el-button>
              </div>
              <el-button type="primary" link size="small" @click="form.rules.push({ full: 0, reduce: 0 })">
                <el-icon><Plus /></el-icon> 添加阶梯
              </el-button>
            </div>
          </el-form-item>
        </template>

        <!-- 秒杀特有字段 -->
        <template v-if="pageType === 'seckill'">
          <el-form-item label="秒杀商品">
            <el-select v-model="form.productId" placeholder="请选择商品" filterable style="width: 100%;">
              <el-option v-for="p in productList" :key="p.id" :label="p.name" :value="p.id" />
            </el-select>
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="秒杀价格">
                <el-input-number v-model="form.seckillPrice" :min="0" :precision="2" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="秒杀库存">
                <el-input-number v-model="form.seckillStock" :min="1" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 拼团特有字段 -->
        <template v-if="pageType === 'group-buy'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="成团人数">
                <el-input-number v-model="form.groupSize" :min="2" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="成团时限(小时)">
                <el-input-number v-model="form.expireHours" :min="1" :max="72" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
          <el-form-item label="拼团价格">
            <el-input-number v-model="form.groupPrice" :min="0" :precision="2" style="width: 200px;" />
          </el-form-item>
        </template>

        <!-- 预售特有字段 -->
        <template v-if="pageType === 'presale'">
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="定金">
                <el-input-number v-model="form.deposit" :min="0" :precision="2" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="尾款">
                <el-input-number v-model="form.finalPayment" :min="0" :precision="2" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 组合套餐特有字段 -->
        <template v-if="pageType === 'combo'">
          <el-form-item label="套餐商品">
            <div class="combo-products">
              <div v-for="(item, idx) in form.comboProducts" :key="idx" class="combo-product-item">
                <el-select v-model="item.productId" placeholder="选择商品" filterable size="small" style="width: 200px;">
                  <el-option v-for="p in productList" :key="p.id" :label="p.name" :value="p.id" />
                </el-select>
                <el-input-number v-model="item.quantity" :min="1" size="small" style="width: 80px;" />
                <span>件</span>
                <el-input-number v-model="item.price" :min="0" :precision="2" size="small" style="width: 120px;" />
                <span>元/件</span>
                <el-button type="danger" link size="small" @click="form.comboProducts.splice(idx, 1)">删除</el-button>
              </div>
              <el-button type="primary" link size="small" @click="form.comboProducts.push({ productId: null, quantity: 1, price: 0 })">
                <el-icon><Plus /></el-icon> 添加商品
              </el-button>
            </div>
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="套餐总价">
                <el-input-number v-model="form.comboPrice" :min="0" :precision="2" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12">
              <el-form-item label="库存">
                <el-input-number v-model="form.comboStock" :min="0" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <!-- 分销特有字段 -->
        <template v-if="pageType === 'distribution'">
          <el-form-item label="佣金比例(%)">
            <el-input-number v-model="form.commissionRate" :min="1" :max="50" style="width: 200px;" />
          </el-form-item>
          <el-form-item label="分销层级">
            <el-radio-group v-model="form.distributionLevel">
              <el-radio :label="1">一级分销</el-radio>
              <el-radio :label="2">二级分销</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-row :gutter="16">
            <el-col :span="12">
              <el-form-item label="一级佣金(%)">
                <el-input-number v-model="form.level1Rate" :min="1" :max="30" style="width: 100%;" />
              </el-form-item>
            </el-col>
            <el-col :span="12" v-if="form.distributionLevel === 2">
              <el-form-item label="二级佣金(%)">
                <el-input-number v-model="form.level2Rate" :min="0" :max="20" style="width: 100%;" />
              </el-form-item>
            </el-col>
          </el-row>
        </template>

        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" :rows="3" placeholder="活动描述" maxlength="500" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="formSaving" @click="submitForm">
          {{ editId ? '更新' : '创建' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMerchantProductList } from '@/api/merchant'
import request from '@/utils/request'

const route = useRoute()

const loading = ref(false)
const dataList = ref<any[]>([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const formSaving = ref(false)
const formDialogVisible = ref(false)
const editId = ref(0)
const productList = ref<any[]>([])

const pageType = computed(() => {
  const path = route.path
  if (path.includes('coupon')) return 'coupon'
  if (path.includes('full-reduction')) return 'full-reduction'
  if (path.includes('seckill')) return 'seckill'
  if (path.includes('group-buy')) return 'group-buy'
  if (path.includes('presale')) return 'presale'
  if (path.includes('combo')) return 'combo'
  if (path.includes('distribution')) return 'distribution'
  return 'coupon'
})

const pageTitle = computed(() => {
  const titles: Record<string, string> = {
    coupon: '优惠券',
    'full-reduction': '满减活动',
    seckill: '秒杀活动',
    'group-buy': '拼团活动',
    presale: '预售活动',
    combo: '组合套餐',
    distribution: '分销管理'
  }
  return titles[pageType.value] || '营销活动'
})

const apiUrl = computed(() => {
  const urls: Record<string, string> = {
    coupon: '/marketing/coupon/list',
    'full-reduction': '/marketing/full-reduction/list',
    seckill: '/marketing/seckill/list',
    'group-buy': '/marketing/group-buy/list',
    presale: '/marketing/presale/list',
    combo: '/marketing/combo/list',
    distribution: '/marketing/distribution/list'
  }
  return urls[pageType.value] || ''
})

const createApiUrl = computed(() => {
  const urls: Record<string, string> = {
    coupon: '/marketing/coupon/create',
    'full-reduction': '/marketing/full-reduction/create',
    seckill: '/marketing/seckill/create',
    'group-buy': '/marketing/group-buy/create',
    presale: '/marketing/presale/create',
    combo: '/marketing/combo',
    distribution: '/marketing/distribution/create'
  }
  return urls[pageType.value] || ''
})

interface FormData {
  name: string
  activityTime: string[]
  description: string
  couponType: string
  value: number
  threshold: number
  totalCount: number
  limitPerUser: number
  rules: { full: number; reduce: number }[]
  productId: number | null
  seckillPrice: number
  seckillStock: number
  groupSize: number
  expireHours: number
  groupPrice: number
  deposit: number
  finalPayment: number
  comboProducts: { productId: number | null; quantity: number; price: number }[]
  comboPrice: number
  comboStock: number
  commissionRate: number
  distributionLevel: number
  level1Rate: number
  level2Rate: number
}

const form = reactive<FormData>({
  name: '',
  activityTime: [],
  description: '',
  couponType: 'reduce',
  value: 0,
  threshold: 0,
  totalCount: 100,
  limitPerUser: 1,
  rules: [{ full: 0, reduce: 0 }],
  productId: null,
  seckillPrice: 0,
  seckillStock: 100,
  groupSize: 2,
  expireHours: 24,
  groupPrice: 0,
  deposit: 0,
  finalPayment: 0,
  comboProducts: [{ productId: null, quantity: 1, price: 0 }],
  comboPrice: 0,
  comboStock: 100,
  commissionRate: 10,
  distributionLevel: 1,
  level1Rate: 10,
  level2Rate: 0
})

onMounted(() => {
  loadData()
  if (['seckill', 'combo'].includes(pageType.value)) {
    loadProducts()
  }
})

const loadProducts = async () => {
  try {
    const res = await getMerchantProductList({ page: 1, size: 500 })
    productList.value = res.data?.records || []
  } catch (e) { /**/ }
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await request({
      url: apiUrl.value,
      method: 'get',
      params: { page: currentPage.value, size: pageSize.value }
    })
    dataList.value = res.data?.data?.records || res.data?.records || []
    total.value = res.data?.data?.total || res.data?.total || 0
  } catch (e) {
    dataList.value = []
  } finally {
    loading.value = false
  }
}

const activityStatusTag = (row: any) => {
  const now = Date.now()
  const start = new Date(row.startTime).getTime()
  const end = new Date(row.endTime).getTime()
  if (!row.status) return 'info'
  if (now < start) return 'warning'
  if (now > end) return ''
  return 'success'
}

const activityStatusText = (row: any) => {
  const now = Date.now()
  const start = new Date(row.startTime).getTime()
  const end = new Date(row.endTime).getTime()
  if (!row.status) return '已停用'
  if (now < start) return '未开始'
  if (now > end) return '已结束'
  return '进行中'
}

const resetForm = () => {
  form.name = ''
  form.activityTime = []
  form.description = ''
  form.couponType = 'reduce'
  form.value = 0
  form.threshold = 0
  form.totalCount = 100
  form.limitPerUser = 1
  form.rules = [{ full: 0, reduce: 0 }]
  form.productId = null
  form.seckillPrice = 0
  form.seckillStock = 100
  form.groupSize = 2
  form.expireHours = 24
  form.groupPrice = 0
  form.deposit = 0
  form.finalPayment = 0
  form.comboProducts = [{ productId: null, quantity: 1, price: 0 }]
  form.comboPrice = 0
  form.comboStock = 100
  form.commissionRate = 10
  form.distributionLevel = 1
  form.level1Rate = 10
  form.level2Rate = 0
  editId.value = 0
}

const openCreateDialog = () => {
  resetForm()
  formDialogVisible.value = true
}

const openEditDialog = (row: any) => {
  editId.value = row.id
  form.name = row.name || ''
  form.description = row.description || ''
  form.activityTime = [row.startTime, row.endTime].filter(Boolean)
  // 不同类型特有字段
  if (pageType.value === 'coupon') {
    form.couponType = row.couponType || 'reduce'
    form.value = row.value || 0
    form.threshold = row.threshold || 0
    form.totalCount = row.totalCount || 100
    form.limitPerUser = row.limitPerUser || 1
  } else if (pageType.value === 'seckill') {
    form.productId = row.productId
    form.seckillPrice = row.seckillPrice || 0
    form.seckillStock = row.seckillStock || 100
  } else if (pageType.value === 'group-buy') {
    form.groupSize = row.groupSize || 2
    form.expireHours = row.expireHours || 24
    form.groupPrice = row.groupPrice || 0
  }
  formDialogVisible.value = true
}

const submitForm = async () => {
  if (!form.name) { ElMessage.warning('请输入活动名称'); return }
  if (form.activityTime.length !== 2) { ElMessage.warning('请选择活动时间'); return }

  formSaving.value = true
  try {
    let payload: any = {
      ...form,
      startTime: form.activityTime[0],
      endTime: form.activityTime[1]
    }
    if (pageType.value === 'combo') {
      payload = {
        combo: {
          name: form.name,
          comboPrice: form.comboPrice,
          startTime: form.activityTime[0],
          endTime: form.activityTime[1],
          description: form.description
        },
        products: (form.comboProducts || [])
          .filter(item => item.productId)
          .map(item => ({
            productId: item.productId,
            quantity: item.quantity || 1
          }))
      }
    }
    if (editId.value) {
      payload.id = editId.value
      await request({ url: `${apiUrl.value}/update`, method: 'put', data: payload })
      ElMessage.success('更新成功')
    } else {
      await request({ url: createApiUrl.value, method: 'post', data: payload })
      ElMessage.success('创建成功')
    }
    formDialogVisible.value = false
    loadData()
  } catch (e: any) {
    ElMessage.error(e?.data?.msg || '操作失败')
  } finally {
    formSaving.value = false
  }
}

const toggleStatus = async (row: any, status: number) => {
  try {
    await ElMessageBox.confirm(`确定要${status === 0 ? '停用' : '启用'}该活动吗？`, '提示')
    await request({
      url: `${apiUrl.value}/status/${row.id}`,
      method: 'put',
      params: { status }
    })
    ElMessage.success('操作成功')
    loadData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.data) ElMessage.error(e.data.msg || '操作失败')
  }
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定要删除该活动吗？删除后不可恢复', '警告', { type: 'warning', confirmButtonText: '删除', confirmButtonClass: 'el-button--danger' })
    await request({ url: `${apiUrl.value}/${row.id}`, method: 'delete' })
    ElMessage.success('删除成功')
    loadData()
  } catch (e: any) {
    if (e !== 'cancel' && e?.data) ElMessage.error(e.data.msg || '删除失败')
  }
}
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.time-range {
  font-size: 12px;
  color: #606266;
}

.rule-list {
  width: 100%;
}

.rule-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 13px;
  color: #606266;
}

.combo-products {
  width: 100%;
}

.combo-product-item {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 13px;
}
</style>
