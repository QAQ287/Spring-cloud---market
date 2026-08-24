<template>
  <div class="admin-layout">
    <el-container>
      <!-- 侧边栏 -->
      <el-aside width="200px" class="sidebar">
        <h2 class="sidebar-title">运营后台</h2>
        <el-menu router :default-active="$route.path">
          <el-menu-item v-if="hasMenu('dashboard')" index="/admin/dashboard">
            <el-icon><DataAnalysis /></el-icon>
            <span>数据大盘</span>
          </el-menu-item>
          <el-sub-menu v-if="hasMenu('system')" index="/admin/system">
            <template #title>
              <el-icon><Setting /></el-icon>
              <span>系统管理</span>
            </template>
            <el-menu-item v-if="hasMenu('system:role')" index="/admin/system/role">角色管理</el-menu-item>
            <el-menu-item v-if="hasMenu('system:menu')" index="/admin/system/menu">菜单管理</el-menu-item>
            <el-menu-item v-if="hasMenu('system:config')" index="/admin/system/config">配置中心</el-menu-item>
            <el-menu-item v-if="hasMenu('system:dict')" index="/admin/system/dict">字典管理</el-menu-item>
            <el-menu-item v-if="hasMenu('system:notice')" index="/admin/system/notice">公告管理</el-menu-item>
            <el-menu-item v-if="hasMenu('system:popup')" index="/admin/system/popup">弹窗管理</el-menu-item>
            <el-menu-item v-if="hasMenu('system:channel')" index="/admin/system/channel">渠道配置</el-menu-item>
            <el-menu-item v-if="hasMenu('system:staff')" index="/admin/system/staff">员工管理</el-menu-item>
          </el-sub-menu>
          <el-sub-menu v-if="hasMenu('risk')" index="/admin/risk">
            <template #title>
              <el-icon><Warning /></el-icon>
              <span>权限&风控</span>
            </template>
            <el-menu-item v-if="hasMenu('risk:content')" index="/admin/risk/content">内容审核</el-menu-item>
            <el-menu-item v-if="hasMenu('risk:violation')" index="/admin/risk/violation">违规处罚</el-menu-item>
          </el-sub-menu>
          <el-menu-item v-if="hasMenu('user')" index="/admin/user">
            <el-icon><User /></el-icon>
            <span>用户管理</span>
          </el-menu-item>
          <el-menu-item v-if="hasMenu('store')" index="/admin/store">
            <el-icon><Shop /></el-icon>
            <span>商家管理</span>
          </el-menu-item>
          <el-sub-menu v-if="hasMenu('marketing')" index="/admin/marketing">
            <template #title>
              <el-icon><Present /></el-icon>
              <span>活动运营</span>
            </template>
            <el-menu-item v-if="hasMenu('marketing:activity')" index="/admin/marketing/activity">活动管理</el-menu-item>
            <el-menu-item v-if="hasMenu('marketing:effect')" index="/admin/marketing/effect">营销效果</el-menu-item>
          </el-sub-menu>
          <el-sub-menu v-if="hasMenu('data')" index="/admin/data">
            <template #title>
              <el-icon><TrendCharts /></el-icon>
              <span>数据分析</span>
            </template>
            <el-menu-item v-if="hasMenu('data:portrait')" index="/admin/data/portrait">用户画像</el-menu-item>
            <el-menu-item v-if="hasMenu('data:traffic')" index="/admin/data/traffic">流量分析</el-menu-item>
          </el-sub-menu>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-container>
        <el-header class="header">
          <div class="header-right">
            <el-dropdown>
              <span class="user-name">{{ userInfo?.nickname || '管理员' }}</span>
              <template #dropdown>
                <el-dropdown-menu>
                  <el-dropdown-item @click="handleLogout">退出登录</el-dropdown-item>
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
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getCurrentUserRoles } from '@/api/admin/role'

const router = useRouter()
const userStore = useUserStore()

const userInfo = userStore.userInfo
// 当前用户拥有的角色 key 列表
const userRoles = ref<string[]>([])

/**
 * 菜单可见性映射表（key -> 允许访问的角色）
 * - 'admin' 角色拥有全部菜单
 * - 其它角色按映射表过滤
 * - 未在映射表中配置的菜单，默认对所有角色可见（兜底）
 */
const menuRoleMap: Record<string, string[]> = {
  // 系统管理：仅超管
  'system': ['super_admin'],
  'system:role': ['super_admin'],
  'system:menu': ['super_admin'],
  'system:config': ['super_admin'],
  'system:dict': ['super_admin'],
  'system:notice': ['super_admin'],
  'system:popup': ['super_admin'],
  'system:channel': ['super_admin'],
  'system:staff': ['super_admin'],
  // 权限&风控：超管 + 风控
  'risk': ['super_admin', 'risk_officer'],
  'risk:content': ['super_admin', 'risk_officer'],
  'risk:violation': ['super_admin', 'risk_officer'],
  // 用户/商家管理：超管 + 运营
  'user': ['super_admin', 'operator'],
  'store': ['super_admin', 'operator'],
  // 活动运营：超管 + 运营
  'marketing': ['super_admin', 'operator'],
  'marketing:activity': ['super_admin', 'operator'],
  'marketing:effect': ['super_admin', 'operator'],
  // 数据分析：超管 + 数据 + 运营
  'data': ['super_admin', 'operator', 'analyst'],
  'data:portrait': ['super_admin', 'operator', 'analyst'],
  'data:traffic': ['super_admin', 'operator', 'analyst'],
  // 数据大盘：全员
  'dashboard': ['super_admin', 'operator', 'risk_officer', 'cs_admin', 'analyst']
}

const hasMenu = (key: string): boolean => {
  // super_admin / admin 均视为超管，拥有全部菜单
  if (userRoles.value.includes('super_admin') || userRoles.value.includes('admin')) return true
  const allowed = menuRoleMap[key]
  if (!allowed) return true // 未配置默认可见
  return allowed.some(r => userRoles.value.includes(r))
}

const loadUserRoles = async () => {
  try {
    const res = await getCurrentUserRoles()
    console.log('[RBAC] /admin/user/info 原始返回:', res)
    const roles = (res as any)?.data?.roles
    console.log('[RBAC] 解析出的 roles:', roles)
    if (Array.isArray(roles)) {
      userRoles.value = roles
      console.log('[RBAC] userRoles 已设置:', userRoles.value)
    } else {
      // 兜底：如果接口没返回 roles，给个 super_admin 让超管能进去排查
      console.warn('[RBAC] roles 不是数组，使用兜底 super_admin')
      userRoles.value = ['super_admin']
    }
  } catch (e) {
    console.error('[RBAC] 加载当前用户角色失败:', e)
    // 兜底：接口报错时给 super_admin，避免超管被锁死
    userRoles.value = ['super_admin']
  }
}

const handleLogout = () => {
  userStore.logout()
  ElMessage.success('已退出')
  router.push('/admin/login')
}

onMounted(() => {
  loadUserRoles()
})
</script>

<style scoped>
.admin-layout {
  height: 100vh;
}

.sidebar {
  background: #001529;
  color: #fff;
}

.sidebar-title {
  padding: 20px;
  margin: 0;
  text-align: center;
  color: #fff;
  font-size: 18px;
}

.header {
  background: #fff;
  box-shadow: 0 1px 4px rgba(0,0,0,0.1);
  display: flex;
  justify-content: flex-end;
  align-items: center;
  padding: 0 20px;
}

.main-content {
  background: #f0f2f5;
  padding: 20px;
}
</style>
