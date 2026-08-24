<template>
  <div class="cart-container">
    <el-header class="header">
      <div class="header-content">
        <h1 class="logo" @click="$router.push('/')">Maket电商</h1>
        <h2>购物车</h2>
      </div>
    </el-header>

    <el-main class="main-content">
      <el-card v-if="cartList.length > 0">
        <!-- 全选 -->
        <div class="select-all">
          <el-checkbox v-model="selectAll" @change="handleSelectAll">全选</el-checkbox>
        </div>

        <!-- 购物车列表 -->
        <div v-for="item in cartList" :key="item.skuId" class="cart-item">
          <el-checkbox v-model="item.selected" @change="(val: any) => handleItemSelect(item.skuId, val)" />
          <img :src="item.image" class="product-image" />
          <div class="product-info">
            <h4>{{ item.productName }}</h4>
            <p class="sku-spec">{{ item.skuSpec || item.specValues }}</p>
            <p class="price">¥{{ item.price }}</p>
          </div>
          <el-input-number
            v-model="item.quantity"
            :min="1"
            :max="item.stock || 999"
            @change="updateQuantity(item)"
          />
          <p class="subtotal">小计: ¥{{ (item.price * item.quantity).toFixed(2) }}</p>
          <el-button type="danger" link @click="removeItem(item.skuId)">删除</el-button>
        </div>

        <!-- 结算栏 -->
        <div class="checkout-bar">
          <div class="total-info">
            <span>已选 {{ selectedCount }} 件商品</span>
            <span class="total-price">合计: ¥{{ totalPrice.toFixed(2) }}</span>
          </div>
          <el-button type="primary" size="large" @click="handleCheckout" :disabled="selectedCount === 0">
            去结算 ({{ selectedCount }})
          </el-button>
        </div>
      </el-card>

      <el-empty v-else description="购物车是空的" />
    </el-main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getCartList, updateQuantity as apiUpdateQuantity, removeFromCart, toggleSelected, toggleAllSelected } from '@/api/cart'

const router = useRouter()

const cartList = ref<any[]>([])
const selectAll = ref(false)

const selectedCount = computed(() => {
  return cartList.value.filter(item => item.selected).length
})

const totalPrice = computed(() => {
  return cartList.value
    .filter(item => item.selected)
    .reduce((sum, item) => sum + item.price * item.quantity, 0)
})

onMounted(() => {
  loadCartList()
})

const loadCartList = async () => {
  try {
    const res = await getCartList()
    cartList.value = res.data.map((item: any) => ({ ...item, selected: item.selected === true }))
    selectAll.value = cartList.value.length > 0 && cartList.value.every(item => item.selected)
  } catch (error) {
    console.error(error)
  }
}

const handleSelectAll = async (val: boolean) => {
  cartList.value.forEach(item => item.selected = val)
  try {
    await toggleAllSelected(val)
  } catch (error) {
    console.error(error)
  }
}

const handleItemSelect = async (skuId: number, val: any) => {
  const selected = val === true
  try {
    await toggleSelected(skuId, selected)
    selectAll.value = cartList.value.every(item => item.selected)
  } catch (error) {
    console.error(error)
  }
}

const updateQuantity = async (item: any) => {
  try {
    await apiUpdateQuantity(item.skuId, item.quantity)
  } catch (error) {
    console.error(error)
  }
}

const removeItem = async (skuId: number) => {
  try {
    await ElMessageBox.confirm('确定要删除吗？', '提示', { type: 'warning' })
    await removeFromCart([skuId])
    ElMessage.success('删除成功')
    loadCartList()
  } catch (error) {
    if (error !== 'cancel') console.error(error)
  }
}

const handleCheckout = () => {
  const selectedItems = cartList.value.filter(item => item.selected)
  if (selectedItems.length === 0) {
    ElMessage.warning('请选择要结算的商品')
    return
  }
  
  // 跳转到结算页面，由结算页调用 /cart/selected 获取选中商品
  router.push('/checkout')
}
</script>

<style scoped>
.cart-container {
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

.select-all {
  padding: 15px 0;
  border-bottom: 1px solid #eee;
}

.cart-item {
  display: flex;
  align-items: center;
  gap: 15px;
  padding: 20px 0;
  border-bottom: 1px solid #eee;
}

.product-image {
  width: 100px;
  height: 100px;
  object-fit: cover;
  border-radius: 4px;
}

.product-info {
  flex: 1;
}

.product-info h4 {
  margin: 0 0 5px 0;
}

.sku-spec {
  color: #999;
  font-size: 12px;
}

.price {
  color: #ff4d4f;
  font-size: 16px;
  font-weight: bold;
}

.subtotal {
  color: #ff4d4f;
  font-size: 18px;
  font-weight: bold;
}

.checkout-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px 0;
  margin-top: 20px;
  border-top: 2px solid #eee;
}

.total-info {
  display: flex;
  gap: 30px;
  font-size: 16px;
}

.total-price {
  color: #ff4d4f;
  font-size: 24px;
  font-weight: bold;
}
</style>
