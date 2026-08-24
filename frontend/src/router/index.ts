import { createRouter, createWebHistory } from 'vue-router'
import NProgress from 'nprogress'
import 'nprogress/nprogress.css'
import { useUserStore } from '@/stores/user'

NProgress.configure({ showSpinner: false })

// 需要登录的路由
const authRoutes = ['/cart', '/checkout', '/orders', '/order', '/payment', '/profile', '/after-sale', '/logistics']

// 路由配置 v2
const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/customer/Login.vue'),
      beforeEnter: () => {
        // 商家/运营模式下访问 /login 自动重定向到对应登录页，确保三端登录页互不干扰
        const appType = import.meta.env.VITE_APP_TYPE
        if (appType === 'merchant') return '/merchant/login'
        if (appType === 'admin') return '/admin/login'
      }
    },
    {
      path: '/merchant/login',
      name: 'MerchantLogin',
      component: () => import('@/views/merchant/MerchantLogin.vue')
    },
    {
      path: '/admin/login',
      name: 'AdminLogin',
      component: () => import('@/views/admin/AdminLogin.vue')
    },
    {
      path: '/merchant/register',
      name: 'MerchantRegister',
      component: () => import('@/views/customer/MerchantRegister.vue')
    },
    {
      path: '/activate',
      name: 'StaffActivation',
      component: () => import('@/views/customer/StaffActivation.vue')
    },
    {
      path: '/',
      name: 'Home',
      component: () => import('@/views/customer/Home.vue'),
      beforeEnter: () => {
        const appType = import.meta.env.VITE_APP_TYPE
        if (appType === 'merchant') return '/merchant/login'
        if (appType === 'admin') return '/admin/login'
      }
    },
    {
      path: '/products',
      name: 'CustomerProductList',
      component: () => import('@/views/customer/ProductList.vue')
    },
    {
      path: '/search',
      name: 'Search',
      component: () => import('@/views/customer/ProductList.vue')
    },
    {
      path: '/product/:id',
      name: 'ProductDetail',
      component: () => import('@/views/customer/ProductDetail.vue')
    },
    {
      path: '/cart',
      name: 'Cart',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/Cart.vue')
    },
    {
      path: '/checkout',
      name: 'Checkout',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/Checkout.vue')
    },
    {
      path: '/orders',
      name: 'OrderList',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/OrderList.vue')
    },
    {
      path: '/order/:orderSn',
      name: 'OrderDetail',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/OrderDetail.vue')
    },
    {
      path: '/payment',
      name: 'Payment',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/Payment.vue')
    },
    {
      path: '/logistics',
      name: 'Logistics',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/Logistics.vue')
    },
    {
      path: '/after-sale/apply',
      name: 'AfterSale',
      meta: { requireAuth: true },
      component: () => import('@/views/customer/AfterSale.vue')
    },
    {
      path: '/profile',
      component: () => import('@/views/customer/Profile.vue'),
      meta: { requireAuth: true },
      redirect: '/profile/overview',
      children: [
        {
          path: 'overview',
          name: 'ProfileOverview',
          component: () => import('@/views/customer/ProfileOverview.vue')
        },
        {
          path: 'address',
          name: 'ProfileAddress',
          component: () => import('@/views/customer/AddressManage.vue')
        },
        {
          path: 'favorite',
          name: 'ProfileFavorite',
          component: () => import('@/views/customer/Favorite.vue')
        },
        {
          path: 'coupons',
          name: 'ProfileCoupons',
          component: () => import('@/views/customer/CouponCenter.vue')
        },
        {
          path: 'redpackets',
          name: 'ProfileRedPackets',
          component: () => import('@/views/customer/RedPacketCenter.vue')
        },
        {
          path: 'points',
          name: 'ProfilePoints',
          component: () => import('@/views/customer/Points.vue')
        },
        {
          path: 'messages',
          name: 'ProfileMessages',
          component: () => import('@/views/customer/Messages.vue')
        },
        {
          path: 'settings',
          name: 'ProfileSettings',
          component: () => import('@/views/customer/ProfileSettings.vue')
        },
        {
          path: 'history',
          name: 'ProfileHistory',
          component: () => import('@/views/customer/BrowseHistory.vue')
        }
      ]
    },
    // 商家后台路由
    {
      path: '/merchant',
      redirect: '/merchant/dashboard',
      meta: { requireAuth: true, requireMerchant: true },
      component: () => import('@/views/merchant/MerchantLayout.vue'),
      children: [
        {
          path: 'dashboard',
          name: 'MerchantDashboard',
          component: () => import('@/views/merchant/Dashboard.vue')
        },
        {
          path: 'product/list',
          name: 'ProductList',
          component: () => import('@/views/merchant/ProductList.vue')
        },
        {
          path: 'product/add',
          name: 'ProductAdd',
          component: () => import('@/views/merchant/ProductAdd.vue')
        },
        {
          path: 'product/edit/:id',
          name: 'ProductEdit',
          component: () => import('@/views/merchant/ProductAdd.vue')
        },
        {
          path: 'product/sku',
          name: 'SkuManage',
          component: () => import('@/views/merchant/SkuManage.vue')
        },
        {
          path: 'product/evaluations',
          name: 'MerchantEvaluations',
          component: () => import('@/views/merchant/EvaluationManage.vue')
        },
        {
          path: 'order/list',
          name: 'MerchantOrderList',
          component: () => import('@/views/merchant/OrderList.vue')
        },
        {
          path: 'order/pending-delivery',
          name: 'MerchantPendingDelivery',
          component: () => import('@/views/merchant/OrderList.vue')
        },
        {
          path: 'order/after-sale',
          name: 'MerchantAfterSale',
          component: () => import('@/views/merchant/AfterSaleManage.vue')
        },
        {
          path: 'order/reconciliation',
          name: 'MerchantReconciliation',
          component: () => import('@/views/merchant/Reconciliation.vue')
        },
        {
          path: 'marketing/coupon',
          name: 'MerchantCoupon',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/full-reduction',
          name: 'MerchantFullReduction',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/seckill',
          name: 'MerchantSeckill',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/group-buy',
          name: 'MerchantGroupBuy',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/presale',
          name: 'MerchantPresale',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/combo',
          name: 'MerchantCombo',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'marketing/distribution',
          name: 'MerchantDistribution',
          component: () => import('@/views/merchant/MarketingCoupon.vue')
        },
        {
          path: 'settings',
          name: 'MerchantSettings',
          component: () => import('@/views/merchant/StoreSettings.vue')
        },
        {
          path: 'staff',
          name: 'MerchantStaff',
          component: () => import('@/views/merchant/StaffManage.vue')
        }
      ]
    },
    // 运营后台路由
    {
      path: '/admin',
      meta: { requireAuth: true, requireAdmin: true },
      component: () => import('@/views/admin/AdminLayout.vue'),
      children: [
        {
          path: 'dashboard',
          name: 'AdminDashboard',
          component: () => import('@/views/admin/Dashboard.vue')
        },
        {
          path: 'system/role',
          name: 'RoleManagement',
          component: () => import('@/views/admin/RoleManagement.vue')
        },
        {
          path: 'system/menu',
          name: 'MenuManagement',
          component: () => import('@/views/admin/MenuManagement.vue')
        },
        {
          path: 'system/config',
          name: 'ConfigCenter',
          component: () => import('@/views/admin/ConfigCenter.vue')
        },
        {
          path: 'system/dict',
          name: 'DictManagement',
          component: () => import('@/views/admin/DictManagement.vue')
        },
        {
          path: 'system/notice',
          name: 'NoticeManagement',
          component: () => import('@/views/admin/NoticeManagement.vue')
        },
        {
          path: 'system/popup',
          name: 'PopupManagement',
          component: () => import('@/views/admin/PopupManagement.vue')
        },
        {
          path: 'system/channel',
          name: 'ChannelManagement',
          component: () => import('@/views/admin/ChannelManagement.vue')
        },
        {
          path: 'system/staff',
          name: 'StaffManagement',
          component: () => import('@/views/admin/StaffManagement.vue')
        },
        {
          path: 'user',
          name: 'UserManagement',
          component: () => import('@/views/admin/UserManagement.vue')
        },
        {
          path: 'store',
          name: 'StoreManagement',
          component: () => import('@/views/admin/StoreManagement.vue')
        },
        {
          path: 'marketing/activity',
          name: 'ActivityManagement',
          component: () => import('@/views/admin/ActivityManagement.vue')
        },
        {
          path: 'marketing/effect',
          name: 'MarketingEffect',
          component: () => import('@/views/admin/MarketingEffect.vue')
        },
        {
          path: 'risk/content',
          name: 'ContentAudit',
          component: () => import('@/views/admin/ContentAudit.vue')
        },
        {
          path: 'risk/violation',
          name: 'ViolationManagement',
          component: () => import('@/views/admin/ViolationManagement.vue')
        },
        {
          path: 'data/portrait',
          name: 'UserPortrait',
          component: () => import('@/views/admin/UserPortrait.vue')
        },
        {
          path: 'data/traffic',
          name: 'TrafficAnalysis',
          component: () => import('@/views/admin/TrafficAnalysis.vue')
        }
      ]
    }
  ]
})

router.beforeEach((to, _from, next) => {
  NProgress.start()
  const userStore = useUserStore()
  const token = userStore.token
  const userType = userStore.userInfo?.userType

  // 根据构建模式 + 已登录 + 角色匹配 → 自动跳转对应首页
  const appType = import.meta.env.VITE_APP_TYPE
  if (to.path === '/' && token) {
    if (appType === 'merchant' && userType === 1) {
      next('/merchant/dashboard')
      return
    } else if (appType === 'admin' && userType === 2) {
      next('/admin/dashboard')
      return
    }
  }

  // 商家端/运营端未登录时访问首页 → 跳转对应登录页
  if (to.path === '/' && !token) {
    if (appType === 'merchant') {
      next('/merchant/login')
      return
    }
    if (appType === 'admin') {
      next('/admin/login')
      return
    }
  }

  // 根据构建模式选择对应登录页
  const loginPage = appType === 'merchant' ? '/merchant/login'
    : appType === 'admin' ? '/admin/login'
    : '/login'

  const isAuthRoute = authRoutes.some(prefix => to.path.startsWith(prefix))

  if ((to.meta.requireAuth || isAuthRoute) && !token) {
    NProgress.done()
    next({ path: loginPage, query: { redirect: to.fullPath } })
    return
  }

  if (to.meta.requireMerchant && userType !== 1) {
    NProgress.done()
    next('/merchant/login')
    return
  }

  if (to.meta.requireAdmin && userType !== 2) {
    NProgress.done()
    next('/admin/login')
    return
  }

  next()
})

router.afterEach(() => {
  NProgress.done()
})

export default router
