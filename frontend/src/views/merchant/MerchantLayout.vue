<template>
  <div class="merchant-layout">
    <el-container>
      <!-- 侧边栏 -->
      <el-aside :width="isCollapse ? '64px' : '220px'" class="sidebar">
        <div class="sidebar-header">
          <span class="logo-icon">M</span>
          <span class="logo-text" v-if="!isCollapse">商家后台</span>
        </div>
        <el-menu
          router
          :default-active="$route.path"
          :collapse="isCollapse"
          background-color="#001529"
          text-color="#ffffffa6"
          active-text-color="#409eff"
          class="side-menu"
        >
          <el-menu-item index="/merchant/dashboard">
            <el-icon><DataLine /></el-icon>
            <span>数据看板</span>
          </el-menu-item>

          <el-sub-menu index="product-group">
            <template #title>
              <el-icon><Goods /></el-icon>
              <span>商品管理</span>
            </template>
            <el-menu-item index="/merchant/product/list">商品列表</el-menu-item>
            <el-menu-item index="/merchant/product/add">新增商品</el-menu-item>
            <el-menu-item index="/merchant/product/sku">SKU/库存</el-menu-item>
            <el-menu-item index="/merchant/product/evaluations">评价管理</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="order-group">
            <template #title>
              <el-icon><Document /></el-icon>
              <span>订单处理</span>
            </template>
            <el-menu-item index="/merchant/order/list">全部订单</el-menu-item>
            <el-menu-item index="/merchant/order/pending-delivery">待发货</el-menu-item>
            <el-menu-item index="/merchant/order/after-sale">售后处理</el-menu-item>
            <el-menu-item index="/merchant/order/reconciliation">结算对账</el-menu-item>
          </el-sub-menu>

          <el-sub-menu index="marketing-group">
            <template #title>
              <el-icon><Present /></el-icon>
              <span>营销工具</span>
            </template>
            <el-menu-item index="/merchant/marketing/coupon">优惠券</el-menu-item>
            <el-menu-item index="/merchant/marketing/full-reduction">满减/打折</el-menu-item>
            <el-menu-item index="/merchant/marketing/seckill">秒杀活动</el-menu-item>
            <el-menu-item index="/merchant/marketing/group-buy">拼团活动</el-menu-item>
            <el-menu-item index="/merchant/marketing/presale">预售活动</el-menu-item>
            <el-menu-item index="/merchant/marketing/combo">组合套餐</el-menu-item>
            <el-menu-item index="/merchant/marketing/distribution">分销管理</el-menu-item>
          </el-sub-menu>

          <el-menu-item index="/merchant/settings">
            <el-icon><Setting /></el-icon>
            <span>店铺设置</span>
          </el-menu-item>

          <el-menu-item index="/merchant/staff">
            <el-icon><UserFilled /></el-icon>
            <span>子账号管理</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-container>
        <el-header class="header">
          <div class="header-left">
            <el-button link @click="isCollapse = !isCollapse">
              <el-icon size="20"><Expand v-if="isCollapse" /><Fold v-else /></el-icon>
            </el-button>
            <el-breadcrumb separator="/">
              <el-breadcrumb-item :to="{ path: '/merchant/dashboard' }">商家后台</el-breadcrumb-item>
              <el-breadcrumb-item v-if="pageTitle">{{ pageTitle }}</el-breadcrumb-item>
            </el-breadcrumb>
          </div>
          <div class="header-right">
            <span class="store-name" v-if="storeInfo?.name">{{ storeInfo.name }}</span>
            <el-badge :value="pendingCount" :hidden="!pendingCount">
              <el-icon size="20" style="cursor:pointer;"><Bell /></el-icon>
            </el-badge>
            <el-dropdown trigger="click">
              <span class="user-avatar">
                <el-avatar :size="32" icon="UserFilled" />
                <span class="user-name">{{ userInfo?.nickname || '商家' }}</span>
                <el-icon><ArrowDown /></el-icon>
              </span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="$router.push('/merchant/settings')">
                    <el-icon><Setting /></el-icon> 店铺设置
                  </el-dropdown-item>
                  <el-dropdown-item @click="$router.push('/merchant/staff')">
                    <el-icon><UserFilled /></el-icon> 子账号管理
                  </el-dropdown-item>
                  <el-dropdown-item divided @click="handleLogout">
                    <el-icon><SwitchButton /></el-icon> 退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </div>
        </el-header>

        <el-main class="main-content">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getMyStore } from '@/api/merchant'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const userInfo = userStore.userInfo
const isCollapse = ref(false)
const pendingCount = ref(0)
const storeInfo = ref<any>(null)

const pageTitle = computed(() => {
  const titles: Record<string, string> = {
    dashboard: '数据看板',
    'product/list': '商品列表',
    'product/add': '新增商品',
    'product/edit': '编辑商品',
    'product/sku': 'SKU/库存管理',
    'product/evaluations': '评价管理',
    'order/list': '全部订单',
    'order/pending-delivery': '待发货',
    'order/after-sale': '售后处理',
    'order/reconciliation': '结算对账',
    'marketing/coupon': '优惠券',
    'marketing/full-reduction': '满减/打折',
    'marketing/seckill': '秒杀活动',
    'marketing/group-buy': '拼团活动',
    'marketing/presale': '预售活动',
    'marketing/combo': '组合套餐',
    'marketing/distribution': '分销管理',
    settings: '店铺设置',
    staff: '子账号管理'
  }
  const path = route.path.replace('/merchant/', '')
  return titles[path] || ''
})

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出')
  router.push('/merchant/login')
}

onMounted(async () => {
  try {
    const res = await getMyStore()
    storeInfo.value = (res as any)?.data
  } catch { /* ignore */ }
})
</script>

<style scoped>
.merchant-layout { height: 100vh; }
.sidebar { background: #001529; transition: width 0.3s; overflow: hidden; }
.sidebar-header { height: 64px; display: flex; align-items: center; justify-content: center; border-bottom: 1px solid #ffffff1a; }
.logo-icon { width: 32px; height: 32px; line-height: 32px; text-align: center; background: #409eff; color: #fff; font-size: 18px; font-weight: 700; border-radius: 6px; flex-shrink: 0; }
.logo-text { color: #fff; font-size: 16px; font-weight: 600; white-space: nowrap; margin-left: 8px; }
.side-menu { border-right: none; }
.side-menu:not(.el-menu--collapse) { width: 220px; }
.header { background: #fff; box-shadow: 0 1px 4px rgba(0,0,0,0.08); display: flex; justify-content: space-between; align-items: center; padding: 0 20px; height: 56px; }
.header-left { display: flex; align-items: center; gap: 16px; }
.header-right { display: flex; align-items: center; gap: 20px; }
.store-name { font-size: 13px; color: #409eff; font-weight: 500; padding: 2px 10px; background: #ecf5ff; border-radius: 4px; }
.user-avatar { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.user-name { font-size: 14px; color: #333; }
.main-content { background: #f0f2f5; padding: 20px; min-height: calc(100vh - 56px); }
</style>
