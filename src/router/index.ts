import { createRouter, createWebHistory } from 'vue-router'
import type { RouteRecordRaw } from 'vue-router'

import HomeView from '../views/HomeView.vue'
import SpiderView from '../views/SpiderView.vue'
import FlowerView from '../views/FlowerView.vue'
import HoneyView from '../views/HoneyView.vue'
import MonitorView from '../views/MonitorView.vue'
import SpiderDetail from '../views/SpiderDetail.vue'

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
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
