<template>
  <div class="checkout-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>订单结算</h2>
      </div>
    </el-header>

    <el-main class="main-content" v-loading="loading">
      <el-row :gutter="20" v-if="orderItems.length > 0">
        <el-col :span="16">
          <!-- 收货地址 -->
          <el-card class="section-card">
            <template #header>
              <div class="card-header">
                <span>收货地址</span>
                <div>
                  <el-button type="primary" link @click="showAddressDialog = true" v-if="addresses.length < 5">+ 新增地址</el-button>
                  <el-button type="primary" link @click="goToAddressManage">管理地址</el-button>
                </div>
              </div>
            </template>
            <el-radio-group v-model="selectedAddressId">
              <el-radio v-for="addr in addresses" :key="addr.id" :value="addr.id" border>
                <div class="address-info">
                  <p>
                    <strong>{{ addr.receiverName }}</strong> {{ addr.receiverPhone }}
                    <el-tag v-if="addr.isDefault === 1" size="small" type="success" style="margin-left: 8px;">默认</el-tag>
                  </p>
                  <p>{{ addr.province }}{{ addr.city }}{{ addr.district }}{{ addr.detailAddress }}</p>
                </div>
              </el-radio>
            </el-radio-group>

          </el-card>

          <!-- 商品清单 -->
          <el-card class="section-card">
            <template #header>
              <span>商品清单</span>
            </template>
            <div v-for="item in orderItems" :key="item.skuId" class="order-item">
              <img :src="item.productImage" class="item-image" />
              <div class="item-info">
                <h4>{{ item.productName }}</h4>
                <p>{{ item.skuSpec }}</p>
              </div>
              <div class="item-price">¥{{ item.price }}</div>
              <div class="item-quantity">x{{ item.quantity }}</div>
            </div>
          </el-card>

          <!-- 配送方式 -->
          <el-card class="section-card">
            <template #header>
              <span>配送方式</span>
            </template>
            <el-radio-group v-model="deliveryType">
              <el-radio value="express">快递配送</el-radio>
              <el-radio value="pickup">门店自提</el-radio>
            </el-radio-group>
          </el-card>

          <!-- 支付方式 -->
          <el-card class="section-card">
            <template #header>
              <span>支付方式</span>
            </template>
            <el-radio-group v-model="payType">
              <el-radio :value="0">微信支付</el-radio>
              <el-radio :value="1">支付宝</el-radio>
              <el-radio :value="2">余额支付</el-radio>
            </el-radio-group>
          </el-card>

          <!-- 优惠券 -->
          <el-card class="section-card">
            <template #header>
              <span>优惠券</span>
            </template>
            <el-select v-model="selectedCouponId" placeholder="请选择优惠券" clearable @change="handleCouponChange" style="width: 100%;">
              <el-option
                v-for="coupon in usableCoupons"
                :key="coupon.id"
                :label="coupon.name"
                :value="coupon.id"
              />
            </el-select>
            <p v-if="selectedCouponId" class="discount-tip">优惠券抵扣 ¥{{ couponAmount.toFixed(2) }}</p>
          </el-card>

          <!-- 红包 -->
          <el-card class="section-card">
            <template #header>
              <span>红包</span>
            </template>
            <el-select v-model="selectedRedPacketId" placeholder="请选择红包" clearable @change="handleRedPacketChange" style="width: 100%;">
              <el-option
                v-for="rp in usableRedPackets"
                :key="rp.id"
                :label="`${rp.name} (¥${rp.amount})`"
                :value="rp.id"
              />
            </el-select>
            <p v-if="selectedRedPacketId" class="discount-tip">红包抵扣 ¥{{ redPacketAmount.toFixed(2) }}</p>
          </el-card>

          <!-- 满减活动 -->
          <el-card class="section-card" v-if="activeFullReductions.length > 0">
            <template #header>
              <span>满减活动</span>
              <el-tag v-if="fullReductionAmount > 0" type="danger" size="small">已减免 ¥{{ fullReductionAmount.toFixed(2) }}</el-tag>
            </template>
            <div v-for="fr in activeFullReductions" :key="fr.id" class="fr-item">
              <div class="fr-name">{{ fr.name }}</div>
              <div class="fr-desc">
                <template v-if="fr.type === 0">满 ¥{{ fr.meetAmount }} 减 ¥{{ fr.reduceAmount }}</template>
                <template v-else-if="fr.type === 1">满 ¥{{ fr.meetAmount }} 打 {{ (fr.discountRate * 10).toFixed(1) }} 折</template>
                <template v-else>每满 ¥{{ fr.meetAmount }} 减 ¥{{ fr.reduceAmount }}</template>
              </div>
              <div class="fr-status">
                <el-tag v-if="goodsTotal >= fr.meetAmount" type="success" size="small">已满足</el-tag>
                <el-tag v-else type="info" size="small">还差 ¥{{ (fr.meetAmount - goodsTotal).toFixed(2) }}</el-tag>
              </div>
            </div>
          </el-card>
        </el-col>

        <el-col :span="8">
          <!-- 订单汇总 -->
          <el-card class="summary-card">
            <h3>订单汇总</h3>
            <div class="summary-item">
              <span>商品总额</span>
              <span>¥{{ goodsTotal.toFixed(2) }}</span>
            </div>
            <div class="summary-item">
              <span>运费</span>
              <span>¥{{ freightAmount.toFixed(2) }}</span>
            </div>
            <div class="summary-item discount" v-if="couponAmount > 0">
              <span>优惠券</span>
              <span>-¥{{ couponAmount.toFixed(2) }}</span>
            </div>
            <div class="summary-item discount" v-if="redPacketAmount > 0">
              <span>红包</span>
              <span>-¥{{ redPacketAmount.toFixed(2) }}</span>
            </div>
            <div class="summary-item discount" v-if="fullReductionAmount > 0">
              <span>满减</span>
              <span>-¥{{ fullReductionAmount.toFixed(2) }}</span>
            </div>
            <el-divider />
            <div class="summary-total">
              <span>应付总额</span>
              <span class="total-price">¥{{ payAmount.toFixed(2) }}</span>
            </div>
            <el-button type="danger" size="large" class="submit-btn" @click="handleSubmitOrder" :loading="submitting">
              提交订单
            </el-button>
          </el-card>
        </el-col>
      </el-row>

      <el-empty v-else description="没有待结算的商品" />
    </el-main>

    <!-- 新增地址对话框 -->
    <el-dialog v-model="showAddressDialog" title="新增地址" width="500px">
      <el-form :model="addressForm" label-width="80px">
        <el-form-item label="收货人"><el-input v-model="addressForm.receiverName" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="addressForm.receiverPhone" /></el-form-item>
        <el-form-item label="省份"><el-input v-model="addressForm.province" placeholder="省份" /></el-form-item>
        <el-form-item label="城市"><el-input v-model="addressForm.city" placeholder="城市" /></el-form-item>
        <el-form-item label="区县"><el-input v-model="addressForm.district" placeholder="区县" /></el-form-item>
        <el-form-item label="详细地址"><el-input v-model="addressForm.detailAddress" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="设为默认">
          <el-switch v-model="addressForm.isDefault" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddressDialog = false">取消</el-button>
        <el-button type="primary" @click="saveAddress" :loading="savingAddress">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, reactive, watch } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { createOrder } from '@/api/order'
import { getAddressList, addAddress } from '@/api/address'
import { getSelectedItems } from '@/api/cart'
import { getProductDetail, getSkuList, getSkuQuote } from '@/api/product'
import { getUserCoupons } from '@/api/coupon'
import { getUserRedPackets } from '@/api/redpacket'
import { getActiveFullReductions, calculateFullReduction } from '@/api/full-reduction'

const generateIdempotentToken = () => {
  return Date.now().toString(36) + Math.random().toString(36).substr(2)
}
const idempotentToken = ref(generateIdempotentToken())

const router = useRouter()
const route = useRoute()

const addresses = ref<any[]>([])
const selectedAddressId = ref<number>()
const orderItems = ref<any[]>([])
const deliveryType = ref('express')
const payType = ref(0)
const freightAmount = ref(0)
const selectedCouponId = ref<number | undefined>()
const couponAmount = ref(0)
const selectedRedPacketId = ref<number | undefined>()
const redPacketAmount = ref(0)
const fullReductionAmount = ref(0)
const submitting = ref(false)
const loading = ref(false)
const showAddressDialog = ref(false)
const savingAddress = ref(false)
const usableCoupons = ref<any[]>([])
const usableRedPackets = ref<any[]>([])
const activeFullReductions = ref<any[]>([])

const addressForm = reactive({
  receiverName: '',
  receiverPhone: '',
  province: '',
  city: '',
  district: '',
  detailAddress: '',
  isDefault: 0
})

const goodsTotal = computed(() => {
  return orderItems.value.reduce((sum, item) => sum + item.price * item.quantity, 0)
})

const payAmount = computed(() => {
  const totalDiscount = couponAmount.value + redPacketAmount.value + fullReductionAmount.value
  return Math.max(0, goodsTotal.value + freightAmount.value - totalDiscount)
})

onMounted(() => {
  initCheckout()
})

const initCheckout = async () => {
  loading.value = true
  try {
    await Promise.all([
      loadAddresses(),
      loadCoupons(),
      loadRedPackets(),
      loadFullReductions()
    ])
    const skuId = route.query.skuId as string | undefined
    const quantity = route.query.quantity ? Number(route.query.quantity) : 1
    const cartIds = route.query.cartIds as string

    if (skuId) {
      // 关键修复：skuId 是雪花算法长 ID，不能用 Number() 转换
      await loadBuyNowItem(skuId, quantity)
    } else if (cartIds) {
      await loadSelectedCartItems(cartIds)
    } else {
      await loadSelectedCartItems('')
    }
  } finally {
    loading.value = false
  }
}

const loadAddresses = async () => {
  try {
    const res = await getAddressList()
    addresses.value = res.data || []
    const defaultAddr = addresses.value.find((a: any) => a.isDefault === 1)
    if (defaultAddr) {
      selectedAddressId.value = defaultAddr.id
    } else if (addresses.value.length > 0) {
      selectedAddressId.value = addresses.value[0].id
    }
  } catch (error) {
    console.error(error)
  }
}

const loadCoupons = async () => {
  try {
    const userRes = await getUserCoupons(0)
    usableCoupons.value = ((userRes.data || []) as any[]).map((item: any) => ({
      ...item,
      id: item.couponId
    }))
  } catch (error) {
    console.error(error)
  }
}

const loadBuyNowItem = async (skuId: number | string, quantity: number) => {
  try {
    // 关键修复：不要用 Number() 转换，雪花算法长 ID 会精度丢失
    const productId = (route.query.spuId || route.query.productId) as string
    const [detailRes, skuRes] = await Promise.all([
      getProductDetail(productId),
      getSkuList(productId)
    ])
    const product = detailRes.data || {}
    // 用字符串比较避免精度丢失
    const sku = (skuRes.data || []).find((s: any) => String(s.id) === String(skuId))
    if (!sku) {
      ElMessage.warning('商品规格不存在')
      return
    }
    orderItems.value = [{
      spuId: product.id,
      skuId: sku.id,
      productName: product.name,
      productImage: sku.image || product.mainImage,
      skuSpec: formatSpecValues(sku.specValues),
      price: Number(sku.price) || 0,
      quantity: quantity,
      storeId: product.storeId,
      storeName: product.storeName
    }]
    await refreshFreight()
  } catch (error) {
    console.error(error)
  }
}

const loadSelectedCartItems = async (cartIds: string) => {
  try {
    const res = await getSelectedItems()
    let list = res.data || []
    if (cartIds) {
      // 关键修复：skuId 是雪花算法长 ID，用字符串比较避免精度丢失
      const ids = cartIds.split(',').map(id => String(id))
      list = list.filter((item: any) => ids.includes(String(item.skuId)))
    }
    orderItems.value = list.map((item: any) => ({
      spuId: item.spuId,
      skuId: item.skuId,
      productName: item.productName,
      productImage: item.image,
      skuSpec: item.skuSpec || item.specValues,
      price: Number(item.price) || 0,
      quantity: item.quantity,
      storeId: item.storeId,
      storeName: item.storeName
    }))
    await refreshFreight()
  } catch (error) {
    console.error(error)
  }
}

const refreshFreight = async () => {
  let maxFee = 0
  for (const item of orderItems.value) {
    if (!item.skuId) continue
    try {
      const res = await getSkuQuote(item.skuId)
      const fee = Number(res.data?.freightFee) || 0
      if (fee > maxFee) maxFee = fee
    } catch (error) {
      console.error(error)
    }
  }
  freightAmount.value = maxFee
}

const handleCouponChange = (couponId: number) => {
  const coupon = usableCoupons.value.find((c: any) => c.id === couponId)
  if (!coupon) {
    selectedCouponId.value = undefined
    couponAmount.value = 0
    return
  }
  if (goodsTotal.value < (coupon.minAmount || 0)) {
    ElMessage.warning('订单金额不满足优惠券使用条件')
    selectedCouponId.value = undefined
    couponAmount.value = 0
    return
  }
  if (coupon.type === 0 || coupon.type === 2) {
    couponAmount.value = Number(coupon.discountAmount) || 0
  } else if (coupon.type === 1) {
    couponAmount.value = goodsTotal.value * (1 - (coupon.discountRate || 1))
  }
}

const loadRedPackets = async () => {
  try {
    const userRes = await getUserRedPackets(0)
    usableRedPackets.value = ((userRes.data || []) as any[]).map((item: any) => ({
      ...item,
      id: item.redPacketId
    }))
  } catch (error) {
    console.error(error)
  }
}

const handleRedPacketChange = (redPacketId: number) => {
  const rp = usableRedPackets.value.find((r: any) => r.id === redPacketId)
  if (!rp) {
    selectedRedPacketId.value = undefined
    redPacketAmount.value = 0
    return
  }
  if (goodsTotal.value < (rp.minAmount || 0)) {
    ElMessage.warning('订单金额不满足红包使用条件，需满¥' + rp.minAmount)
    selectedRedPacketId.value = undefined
    redPacketAmount.value = 0
    return
  }
  redPacketAmount.value = Number(rp.amount) || 0
}

const loadFullReductions = async () => {
  try {
    const res = await getActiveFullReductions()
    activeFullReductions.value = res.data || []
    calculateFullReductionAmount()
  } catch (error) {
    console.error(error)
  }
}

// 监听商品总额变化，重新计算满减
let goodsTotalInitialized = false
watch(goodsTotal, (newVal) => {
  // 首次加载时不触发（等商品加载完成）
  if (!goodsTotalInitialized && newVal > 0) {
    goodsTotalInitialized = true
  }
  if (goodsTotalInitialized) {
    calculateFullReductionAmount()
  }
  // 重新校验已选的优惠券和红包
  if (selectedCouponId.value) {
    handleCouponChange(selectedCouponId.value)
  }
  if (selectedRedPacketId.value) {
    handleRedPacketChange(selectedRedPacketId.value)
  }
})

const calculateFullReductionAmount = async () => {
  if (goodsTotal.value <= 0) {
    fullReductionAmount.value = 0
    return
  }
  // 检查是否可选了优惠券或红包，且满减不可叠加
  const hasNonStackable = activeFullReductions.value.some((fr: any) => fr.stackable === 0)
  if ((selectedCouponId.value || selectedRedPacketId.value) && hasNonStackable) {
    fullReductionAmount.value = 0
    return
  }
  try {
    const res = await calculateFullReduction(goodsTotal.value)
    fullReductionAmount.value = Number(res.data) || 0
  } catch (error) {
    console.error(error)
    fullReductionAmount.value = 0
  }
}

const handleSubmitOrder = async () => {
  if (!selectedAddressId.value) {
    ElMessage.warning('请选择收货地址')
    return
  }
  if (orderItems.value.length === 0) {
    ElMessage.warning('没有可结算的商品')
    return
  }
  if (orderItems.value.some(item => !item.price || item.price <= 0)) {
    ElMessage.warning('商品价格异常，请刷新页面后重试')
    return
  }

  const address = addresses.value.find((a: any) => a.id === selectedAddressId.value)

  try {
    submitting.value = true
    const res = await createOrder({
      receiverName: address.receiverName,
      receiverPhone: address.receiverPhone,
      receiverProvince: address.province,
      receiverCity: address.city,
      receiverDistrict: address.district,
      receiverDetailAddress: address.detailAddress,
      items: orderItems.value.map(item => ({
        spuId: item.spuId,
        skuId: item.skuId,
        productName: item.productName,
        productImage: item.productImage,
        skuSpec: item.skuSpec,
        price: Number(item.price) || 0,
        quantity: Number(item.quantity) || 1,
        storeId: item.storeId
      })),
      couponId: selectedCouponId.value || undefined,
      couponAmount: couponAmount.value || 0,
      redPacketId: selectedRedPacketId.value || undefined,
      redPacketAmount: redPacketAmount.value || 0,
      fullReductionAmount: fullReductionAmount.value || 0,
      discountAmount: (couponAmount.value + redPacketAmount.value + fullReductionAmount.value) || 0,
      freightAmount: freightAmount.value || 0,
      payType: payType.value,
      orderType: 0,
      source: 0,
      remark: '',
      idempotentToken: idempotentToken.value
    })

    ElMessage.success('订单创建成功')
    router.push({
      path: '/payment',
      query: {
        orderSn: res.data.orderSn,
        amount: payAmount.value,
        payType: payType.value
      }
    })
  } catch (error) {
    console.error(error)
  } finally {
    submitting.value = false
  }
}

const saveAddress = async () => {
  if (!addressForm.receiverName || !addressForm.receiverPhone || !addressForm.detailAddress) {
    ElMessage.warning('请填写完整地址信息')
    return
  }
  if (addresses.value.length >= 5) {
    ElMessage.warning('最多只能保存 5 个收货地址')
    return
  }
  savingAddress.value = true
  try {
    await addAddress({
      receiverName: addressForm.receiverName,
      receiverPhone: addressForm.receiverPhone,
      province: addressForm.province,
      city: addressForm.city,
      district: addressForm.district,
      detailAddress: addressForm.detailAddress,
      isDefault: addressForm.isDefault
    })
    ElMessage.success('地址保存成功')
    showAddressDialog.value = false
    resetAddressForm()
    await loadAddresses()
  } catch (error) {
    console.error(error)
  } finally {
    savingAddress.value = false
  }
}

const resetAddressForm = () => {
  addressForm.receiverName = ''
  addressForm.receiverPhone = ''
  addressForm.province = ''
  addressForm.city = ''
  addressForm.district = ''
  addressForm.detailAddress = ''
  addressForm.isDefault = 0
}

const goToAddressManage = () => {
  router.push('/profile/address')
}

const formatSpecValues = (specValues: any) => {
  if (!specValues) return ''
  if (typeof specValues === 'string') {
    try {
      const obj = JSON.parse(specValues)
      return Object.values(obj).join(' / ')
    } catch (e) {
      return specValues
    }
  }
  return Object.values(specValues).join(' / ')
}
</script>

<style scoped>
.checkout-container {
  min-height: 100vh;
  background: #f5f5f5;
}

.header {
  background: #fff;
  box-shadow: 0 2px 8px rgba(0,0,0,0.1);
}

.header-content {
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  align-items: center;
  gap: 20px;
}

.logo {
  color: #409eff;
  font-size: 24px;
  cursor: pointer;
}

.main-content {
  max-width: 1200px;
  margin: 0 auto;
  padding: 30px;
}

.section-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.address-info {
  display: inline-block;
  margin-left: 10px;
}

:deep(.el-radio-group) {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
}

:deep(.el-radio) {
  display: flex;
  align-items: flex-start;
  height: auto;
  min-height: 60px;
  padding: 12px 16px;
  margin-right: 0;
  white-space: normal;
  line-height: 1.6;
}

:deep(.el-radio__input) {
  margin-top: 4px;
}

:deep(.el-radio__label) {
  white-space: normal;
  padding-left: 8px;
}

.order-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 15px 0;
  border-bottom: 1px solid #eee;
}

.item-image {
  width: 80px;
  height: 80px;
  object-fit: cover;
  border-radius: 4px;
}

.item-info {
  flex: 1;
}

.item-price {
  color: #ff4d4f;
  font-weight: bold;
}

.summary-card h3 {
  margin-bottom: 20px;
}

.summary-item {
  display: flex;
  justify-content: space-between;
  margin: 15px 0;
}

.discount {
  color: #ff4d4f;
}

.discount-tip {
  color: #ff4d4f;
  margin-top: 10px;
  font-size: 14px;
}

.summary-total {
  display: flex;
  justify-content: space-between;
  font-size: 18px;
  font-weight: bold;
  margin: 20px 0;
}

.total-price {
  color: #ff4d4f;
  font-size: 24px;
}

.submit-btn {
  width: 100%;
  margin-top: 20px;
}

.fr-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
  border-bottom: 1px solid #f0f0f0;
}

.fr-item:last-child {
  border-bottom: none;
}

.fr-name {
  font-weight: bold;
  flex: 1;
}

.fr-desc {
  color: #ff4d4f;
  margin: 0 15px;
  font-size: 14px;
}

.fr-status {
  flex-shrink: 0;
}
</style>
