import { defineStore } from 'pinia'
import { login as loginApi, getProfile } from '@/api/user'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem('cotra_token') || '',
    user: JSON.parse(localStorage.getItem('cotra_user') || 'null')
  }),
  getters: {
    isLogin: (s) => !!s.token,
    userId: (s) => s.user?.id,
    nickname: (s) => s.user?.nickname || s.user?.username || '游客'
  },
  actions: {
    async login(form) {
      const data = await loginApi(form)   // { token, user }
      this.token = data.token
      this.user = data.user
      localStorage.setItem('cotra_token', data.token)
      localStorage.setItem('cotra_user', JSON.stringify(data.user || null))
    },
    async fetchProfile() {
      const u = await getProfile()
      this.user = u
      localStorage.setItem('cotra_user', JSON.stringify(u))
    },
    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('cotra_token')
      localStorage.removeItem('cotra_user')
    }
  }
})
