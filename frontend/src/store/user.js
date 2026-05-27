/**
 * 用户状态管理 Store
 * 统一管理 Token 和用户信息，消除散落的 localStorage 调用
 */
import { defineStore } from 'pinia'

const TOKEN_KEY='logistics_token'
const USER_INFO_KEY = 'logistics_user_info'
const REFRESH_TOKEN_KEY='logistics_refresh_token'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: (() => {
      try {
        const raw = localStorage.getItem(USER_INFO_KEY)
        return raw ? JSON.parse(raw) : null
      } catch {
        return null
      }
    })(),
  }),

  getters: {
    /** 是否已登录 */
    isLoggedIn: (state) => !!state.token,
    /** 当前角色 */
    role: (state) => state.userInfo?.role || null,
    /** 是否管理员 */
    isAdmin: (state) => state.userInfo?.role === 'ADMIN',
    /** 是否配送员 */
    isCourier: (state) => state.userInfo?.role === 'COURIER',
    isCustomer: (state) => state.userInfo?.role === 'CUSTOMER',
    customerPhone: (state) => state.userInfo?.phone || null,
    customerName: (state) => state.userInfo?.nickname || null,
    /** 配送员 ID */
    courierId: (state) => state.userInfo?.courierId || null,
    /** 配送员姓名 */
    courierName: (state) => state.userInfo?.name || null,
    /** 用户名 */
    username: (state) => state.userInfo?.username || null,
  },

  actions: {
    /** 登录成功：保存 token + 用户信息 */
    login(token, userInfo, refreshToken) {
      this.token = token
      this.userInfo = userInfo
      localStorage.setItem(TOKEN_KEY, token)
      localStorage.setItem(USER_INFO_KEY, JSON.stringify(userInfo))
      if (refreshToken) localStorage.setItem(REFRESH_TOKEN_KEY, refreshToken)
    },

    /** 登出：清除所有状态 */
    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(REFRESH_TOKEN_KEY)
      localStorage.removeItem(USER_INFO_KEY)
    },

    /** 更新用户信息（如配送员修改头像等） */
    updateUserInfo(info) {
      this.userInfo = { ...this.userInfo, ...info }
      localStorage.setItem(USER_INFO_KEY, JSON.stringify(this.userInfo))
    },
  },
})
