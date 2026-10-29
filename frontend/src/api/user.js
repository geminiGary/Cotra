import request from '@/utils/request'

export const register = (data) => request.post('/auth/register', data)
export const login = (data) => request.post('/auth/login', data)
export const getCurrentUser = () => request.get('/auth/me', { silentUnauthorized: true, timeout: 3000 })
export const logout = () => request.post('/auth/logout')
export function updateNickname(nickname) {
  return request.patch('/users/me/nickname', { nickname })
}
