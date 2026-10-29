import axios from 'axios'
import { ElMessage } from 'element-plus'

const service = axios.create({
  baseURL: '/api',
  timeout: 20000,
  withCredentials: true
})

service.interceptors.response.use(
  (response) => response.data,
  (error) => {
    // 首次打开页面时，/auth/me 返回 401 只是表示还没登录。
    if (!error.config?.silentError && !(error.response?.status === 401 && error.config?.silentUnauthorized)) {
      const message = error.response?.data?.message
        || (error.response ? '请求失败，请稍后重试' : '无法连接服务器，请确认后端已启动')
      ElMessage.error(message)
    }
    return Promise.reject(error)
  }
)

export default service
