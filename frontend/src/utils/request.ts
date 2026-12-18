import axios, { AxiosInstance, AxiosResponse } from 'axios'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

const service: AxiosInstance = axios.create({
  baseURL: (import.meta.env.VITE_API_BASE_URL || '') + '/api',
  timeout: 15000
})

/**
 * 错误消息映射表
 */
const ERROR_MESSAGES: Record<number, string> = {
  400: '请求参数错误',
  401: '登录已过期，请重新登录',
  403: '没有权限访问',
  404: '请求的资源不存在',
  405: '请求方法不允许',
  408: '请求超时',
  500: '服务器内部错误',
  502: '网关错误',
  503: '服务暂不可用',
  504: '网关超时'
}

/**
 * 获取友好的错误提示信息
 */
function getErrorMessage(error: any): string {
  // 网络断开
  if (!window.navigator.onLine) {
    return '网络连接已断开，请检查网络设置'
  }

  // 请求超时
  if (error.code === 'ECONNABORTED' || error.message?.includes('timeout')) {
    return '请求超时，请稍后重试'
  }

  // 网络错误（无法连接到服务器）
  if (error.code === 'ERR_NETWORK' || error.message === 'Network Error') {
    return '网络异常，无法连接到服务器'
  }

  // HTTP 状态码错误
  if (error.response) {
    const status = error.response.status
    return ERROR_MESSAGES[status] || `请求失败（${status}）`
  }

  // 其他错误
  return error.message || '请求失败，请稍后重试'
}

// 请求拦截器
service.interceptors.request.use(
  (config) => {
    const userStore = useUserStore()
    if (userStore.token) {
      config.headers['satoken'] = userStore.token
    }
    return config
  },
  (error) => {
    ElMessage.error('请求发送失败')
    console.error('请求错误:', error)
    return Promise.reject(error)
  }
)

// 响应拦截器
service.interceptors.response.use(
  (response: AxiosResponse) => {
    const res = response.data
    if (res.code !== 200) {
      // 业务错误提示
      ElMessage.error(res.msg || '操作失败')

      // 401: 未登录或token过期
      if (res.code === 401) {
        const userStore = useUserStore()
        userStore.logout()
        redirectToLogin()
      }

      return Promise.reject(new Error(res.msg || '操作失败'))
    }

    return res
  },
  (error) => {
    const message = getErrorMessage(error)
    ElMessage.error(message)
    console.error('响应错误:', error)

    // 401 未授权，跳转登录
    if (error.response?.status === 401) {
      const userStore = useUserStore()
      userStore.logout()
      redirectToLogin()
    }

    return Promise.reject(error)
  }
)

function redirectToLogin() {
  const path = window.location.pathname
  const appType = import.meta.env.VITE_APP_TYPE
  const loginPage = appType === 'merchant' ? '/merchant/login'
    : appType === 'admin' ? '/admin/login'
    : '/login'
  if (path === loginPage || path === '/login' || path === '/merchant/login' || path === '/admin/login') {
    return
  }
  const redirect = encodeURIComponent(path + window.location.search)
  window.location.href = `${loginPage}?redirect=${redirect}`
}

export default service
