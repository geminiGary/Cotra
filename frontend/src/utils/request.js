import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'

const service = axios.create({
  baseURL: import.meta.env.VITE_API_BASE || '/api',
  timeout: 20000
})

service.interceptors.request.use((config) => {
  const token = localStorage.getItem('cotra_token')
  if (token) config.headers.Authorization = `Bearer ${token}`
  return config
})

let redirecting = false
function toLogin() {
  localStorage.removeItem('cotra_token')
  localStorage.removeItem('cotra_user')
  if (redirecting) return
  redirecting = true
  ElMessage.warning('登录已过期，请重新登录')
  router.replace({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
  setTimeout(() => (redirecting = false), 800)
}

service.interceptors.response.use(
  (response) => {
    if (response.config.responseType === 'blob') return response.data
    const body = response.data
    // 命中统一协议：{ code, message, data }
    if (body && typeof body === 'object' && !Array.isArray(body) && 'code' in body) {
      if (body.code === 200 || body.code === 0) return body.data
      if (body.code === 401) { toLogin(); return Promise.reject(new Error(body.message)) }
      ElMessage.error(body.message || '请求失败')
      return Promise.reject(new Error(body.message || '请求失败'))
    }
    return body
  },
  (error) => {
    const status = error.response?.status
    if (status === 401) toLogin()
    else if (status === 403) ElMessage.error('没有权限访问该资源')
    else if (status === 404) ElMessage.error('接口不存在，请检查后端路由')
    else ElMessage.error(error.response?.data?.message || error.message || '网络异常')
    return Promise.reject(error)
  }
)

export default service
