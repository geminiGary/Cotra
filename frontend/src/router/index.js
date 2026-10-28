import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '登录' } },
  { path: '/register', name: 'register', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '注册' } },
  {
    path: '/',
    component: () => import('@/layout/AppLayout.vue'),
    redirect: '/login',
    children: [
      { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '我的账号' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/profile' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  // 登录页先显示，会话恢复由登录页在后台完成。
  if (to.meta.public) {
    if (userStore.isLogin) return { path: '/profile' }
    return true
  }
  try {
    await userStore.fetchCurrentUser()
  } catch {
    userStore.clearSession()
    return { path: '/login' }
  }
  if (!userStore.isLogin) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

router.afterEach((to) => {
  document.title = `${to.meta.title || 'CoTra'} · CoTra 旅行记录`
})

export default router
