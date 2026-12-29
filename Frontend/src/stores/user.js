import { defineStore } from 'pinia'
import { api } from '../api'

/**
 * 当前登录用户与数量状态（头部显示）
 */
export const useUserStore = defineStore('user', {
  state: () => ({
    loggedIn: false,
    user: null,
    cartCount: 0,
    wishlistCount: 0,
    libraryCount: 0,
    loaded: false,
  }),
  actions: {
    async fetchMe() {
      try {
        const res = await api.me()
        if (res.code === 200 && res.data) {
          this.loggedIn = !!res.data.loggedIn
          this.user = res.data.user || null
          this.cartCount = res.data.cartCount || 0
          this.wishlistCount = res.data.wishlistCount || 0
          this.libraryCount = res.data.libraryCount || 0
        }
      } catch (e) {
        /* 忽略 */
      } finally {
        this.loaded = true
      }
    },
    async logout() {
      try {
        await api.logout()
      } catch (e) {
        /* 忽略 */
      }
      this.reset()
    },
    reset() {
      this.loggedIn = false
      this.user = null
      this.cartCount = 0
      this.wishlistCount = 0
      this.libraryCount = 0
      localStorage.removeItem('token')
    },
  },
})
