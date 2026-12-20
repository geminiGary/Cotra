import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/store/user'
import { getLoginRedirect } from '@/utils/authRedirect'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '登录' } },
  { path: '/register', name: 'register', component: () => import('@/views/LoginView.vue'), meta: { public: true, title: '注册' } },
  {
    path: '/',
    component: () => import('@/layout/AppLayout.vue'),
    redirect: '/trips',
    children: [
      { path: 'trips', name: 'trips', component: () => import('@/views/TripListView.vue'), meta: { title: '我的旅行' } },
      { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '我的账号' } },
      { path: 'trip-edit/:tripId', name: 'trip-edit', component: () => import('@/views/TripCreateView.vue'), props: { editing: true }, meta: { title: '编辑旅行' } },
      { path: 'trip-create', name: 'trip-create', component: () => import('@/views/TripCreateView.vue'), meta: { title: '新建旅行' } },
      { path: 'trip-detail/:tripId?', name: 'trip-detail', component: () => import('@/views/TripDetailView.vue'), meta: { title: '查看旅行' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/trips' }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.path !== from.path) return { top: 0 }
  }
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  // 登录页先显示，会话恢复由登录页在后台完成。
  if (to.meta.public) {
    if (userStore.isLogin) return { path: getLoginRedirect(to.query.redirect) }
    return true
  }
  try {
    await userStore.fetchCurrentUser()
  } catch {
    userStore.clearSession()
    return { path: '/login', query: { redirect: to.fullPath } }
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
