import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { public: true } },
  {
    path: '/',
    component: () => import('@/layout/AppLayout.vue'),
    redirect: '/trips',
    children: [
      { path: 'trips', name: 'trips', component: () => import('@/views/TripListView.vue'), meta: { title: '我的旅行' } },
      { path: 'trips/:id', name: 'tripDetail', component: () => import('@/views/TripDetailView.vue'), props: true, meta: { title: '旅行详情' } },
      { path: 'timeline', name: 'timeline', component: () => import('@/views/TimelineView.vue'), meta: { title: '时间轴回顾' } },
      { path: 'profile', name: 'profile', component: () => import('@/views/ProfileView.vue'), meta: { title: '个人资料' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/trips' }
]

const router = createRouter({ history: createWebHistory(), routes })

router.beforeEach((to) => {
  const token = localStorage.getItem('cotra_token')
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && token) return { path: '/trips' }
  document.title = to.meta.title ? `${to.meta.title} · CoTra` : 'CoTra 旅行记录'
  return true
})

export default router
