import { defineStore } from 'pinia'
import { login as loginApi, logout as logoutApi, getCurrentUser } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    user: null,
    sessionChecked: false
  }),
  getters: {
    isLogin: (state) => state.user !== null,
    userId: (state) => state.user?.id,
    displayName: (state) => state.user ? state.user.nickname?.trim() || state.user.username || `用户 #${state.user.id}` : '游客'
  },
  actions: {
    async login(form) {
      this.user = await loginApi({ username: form.username, password: form.password })
      this.sessionChecked = true
    },
    async fetchCurrentUser() {
      try {
        this.user = await getCurrentUser()
        this.sessionChecked = true
      } catch (error) {
        if (error.response?.status !== 401) throw error
        this.clearSession()
      }
      return this.user
    },
    clearSession() {
      this.user = null
      this.sessionChecked = true
    },
    async logout() {
      await logoutApi()
      this.clearSession()
    }
  }
})
