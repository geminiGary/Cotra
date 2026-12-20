import { onBeforeUnmount, ref, shallowRef, watchEffect } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/store/user'

export const time = value => String(value || '').replace('T', ' ').slice(0, 19).replace(/(\d\d:\d\d):00$/, '$1')
export const area = visit => [visit.parentRegionName, visit.regionName].filter(Boolean).join(' · ')
export const visitLabel = visit => visit ? visit.locationName + ' · ' + time(visit.visitedAt) : '整趟旅行'
export const memberName = member => member.nickname || member.username || '用户 #' + member.userId
function errorText(error) {
  if (error.response?.data?.message) return error.response.data.message
  if (error.code === 'ECONNABORTED') return '请求超时，请刷新确认结果后再试'
  if (error.isAxiosError) return '请求失败，请检查网络连接后重试'
  return error.message || '请求失败，请稍后重试'
}

function useFailure() {
  const user = useUserStore()
  const router = useRouter()
  const route = useRoute()
  return error => {
    if (error.response?.status === 401 && user.isLogin) {
      user.clearSession()
      router.replace({ path: '/login', query: { redirect: route.fullPath } })
    }
    return errorText(error)
  }
}

// 依赖变化时取消上一次查询，防止较慢的返回结果覆盖新筛选。
export function useQuery(fetch, initial = null) {
  const data = shallowRef(initial)
  const loading = ref(false)
  const error = ref('')
  const version = ref(0)
  const failure = useFailure()
  watchEffect(async onCleanup => {
    void version.value
    const controller = new AbortController()
    const { signal } = controller
    onCleanup(() => controller.abort())
    loading.value = true
    error.value = ''
    data.value = initial
    try {
      const result = await fetch(signal)
      if (!signal.aborted) data.value = result
    } catch (e) {
      if (!signal.aborted) error.value = failure(e)
    } finally {
      if (!signal.aborted) loading.value = false
    }
  })
  return { data, loading, error, reload: () => version.value++ }
}

export function useAction() {
  const busy = ref(false)
  const failure = useFailure()
  let alive = true
  onBeforeUnmount(() => { alive = false })
  async function confirmDelete(message, confirmButtonText = '删除') {
    if (!alive) return false
    await ElMessageBox.confirm(message, '确认删除', {
      type: 'warning', confirmButtonText, cancelButtonText: '取消'
    })
    return alive
  }
  async function run(action, message, confirm) {
    if (busy.value) return false
    busy.value = true
    try {
      if (confirm) await confirmDelete(confirm)
      if (!alive) return false
      await action()
      if (alive && message) ElMessage.success(message)
      return alive
    } catch (e) {
      if (alive && e !== 'cancel' && e !== 'close') ElMessage.error(failure(e))
      return false
    } finally {
      busy.value = false
    }
  }
  return { busy, run, confirmDelete }
}
