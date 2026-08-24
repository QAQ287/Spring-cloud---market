import { defineStore } from 'pinia'
import { ref } from 'vue'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(localStorage.getItem('token') || '')
  const savedUserInfo = localStorage.getItem('userInfo')
  const userInfo = ref<any>(savedUserInfo ? JSON.parse(savedUserInfo) : null)

  function setToken(newToken: string) {
    token.value = newToken
    localStorage.setItem('token', newToken)
  }

  function setUserInfo(info: any) {
    userInfo.value = info
    if (info) {
      localStorage.setItem('userInfo', JSON.stringify(info))
    } else {
      localStorage.removeItem('userInfo')
    }
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  /**
   * 检查登录状态，如果有token但没有userInfo，尝试恢复
   */
  function checkAuth(): boolean {
    return !!token.value
  }

  /**
   * 是否已登录
   */
  function isLogin(): boolean {
    return !!token.value
  }

  /**
   * 是否是管理员
   */
  function isAdmin(): boolean {
    return userInfo.value?.userType === 2
  }

  /**
   * 是否是商家
   */
  function isMerchant(): boolean {
    return userInfo.value?.userType === 1
  }

  /**
   * 获取用户ID
   */
  function getUserId(): number | undefined {
    return userInfo.value?.userId ?? userInfo.value?.id
  }

  /**
   * 获取用户名
   */
  function getUsername(): string {
    return userInfo.value?.nickname || userInfo.value?.username || ''
  }

  return {
    token,
    userInfo,
    setToken,
    setUserInfo,
    logout,
    checkAuth,
    isLogin,
    isAdmin,
    isMerchant,
    getUserId,
    getUsername
  }
})
