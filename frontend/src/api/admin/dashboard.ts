import request from '@/utils/request'

// 运营大盘数据
export interface DashboardData {
  totalUsers: number
  todayNewUsers: number
  totalOrders: number
  todayOrders: number
  totalRevenue: number
  todayRevenue: number
  totalProducts: number
  totalSales: number
  totalStores: number
}

// 获取运营大盘数据
export function getDashboardData() {
  return request<DashboardData>({
    url: '/admin/dashboard',
    method: 'get'
  })
}

// 获取运营大盘图表数据（真数据聚合）
export function getDashboardCharts() {
  return request({
    url: '/admin/dashboard/charts',
    method: 'get'
  })
}
