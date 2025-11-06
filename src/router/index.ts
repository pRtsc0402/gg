import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

import HomeView from '../views/HomeView.vue'
import SpiderView from '../views/SpiderView.vue'
import FlowerView from '../views/FlowerView.vue'
import HoneyView from '../views/HoneyView.vue'
import MonitorView from '../views/MonitorView.vue'
import SpiderDetail from '../views/SpiderDetail.vue'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import AdminView from '../views/AdminView.vue'

const routes: RouteRecordRaw[] = [
  { path: '/', redirect: '/home' },
  { path: '/home', component: HomeView, meta: { title: '温室首页' } },
  { path: '/spider', component: SpiderView, meta: { title: '爬虫区' } },
  { path: '/flower', component: FlowerView, meta: { title: '花卉区' } },
  { path: '/honey', component: HoneyView, meta: { title: '蜂房区' } },
  { path: '/monitor', component: MonitorView, meta: { title: '数据监控区' } },
  { path: '/spider/:id', component: SpiderDetail, props: true, meta: { title: '爬虫区详情' } },
  { path: '/flower/:id', component: SpiderDetail, props: true, meta: { title: '花卉区详情' } },
  { path: '/honey/:id', component: SpiderDetail, props: true, meta: { title: '蜂房区详情' } },
  { path: '/login', component: LoginView, meta: { title: '登录' } },
  { path: '/register', component: RegisterView, meta: { title: '注册' } },
  { path: '/admin', component: AdminView, meta: { title: '管理员面板', requiresAdmin: true } },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  const publicPaths = ['/login', '/register']
  const isPublic = publicPaths.includes(to.path)
  const hasToken = !!auth.token
  // 管理员专属路由
  if (to.path.startsWith('/admin')) {
    if (!hasToken) {
      return { path: '/login', query: { redirect: to.fullPath } }
    }
    if (!auth.isAdmin) {
      return { path: '/home' }
    }
    return true
  }
  if (!isPublic && !hasToken) {
    return {
      path: '/login',
      query: { redirect: to.fullPath },
    }
  }
  return true
})

export default router
