import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'


import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'

const app = createApp(App)

const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(ElementPlus)

router.afterEach((to) => {
  document.title = (to.meta?.title as string) || 'Greenhouse'
})

// 项目首次加载时清空登录数据（使用 sessionStorage 标记），刷新页面不清空
const auth = useAuthStore()
const firstLoad = !sessionStorage.getItem('app_initialized')
if (firstLoad) {
  auth.logout()
  sessionStorage.setItem('app_initialized', '1')
} else {
  if (auth.token) {
    auth.refreshMe().catch(() => {})
  }
}

app.mount('#app')
