<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { User, SwitchButton, Menu as MenuIcon, DataAnalysis } from '@element-plus/icons-vue'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const activeMenu = computed(() => route.path.startsWith('/spider')
|| route.path.startsWith('/flower')
|| route.path.startsWith('/honey')
|| route.path.startsWith('/monitor')
  ? `/${route.path.split('/')[1]}`
  : '/home')
</script>

<template>
<el-container class="layout">
<el-aside width="220px" class="aside">
  <div class="brand">🌿 Greenhouse</div>
  <el-menu :default-active="activeMenu" router>
    <el-menu-item index="/home">
      <el-icon><MenuIcon /></el-icon>
      <span>首页</span>
    </el-menu-item>
    <el-menu-item index="/spider">
      <span>🕷️ 爬虫区</span>
    </el-menu-item>
    <el-menu-item index="/flower">
      <span>🌸 花卉区</span>
    </el-menu-item>
    <el-menu-item index="/honey">
      <span>🍯 蜂房区</span>
    </el-menu-item>
    <el-menu-item index="/monitor">
      <el-icon><DataAnalysis /></el-icon>
      <span>📊 数据监控区</span>
    </el-menu-item>
  </el-menu>
</el-aside>

<el-container>
  <el-header class="header">
    <div class="title">智能温室管理系统</div>
    <div class="user">
      <el-icon><User /></el-icon>
      <span class="username">{{ auth.username || '游客' }}</span>
      <template v-if="auth.token">
        <el-button type="danger" size="small" @click="() => { auth.logout(); router.push('/login') }">
          <el-icon><SwitchButton /></el-icon>
          退出
        </el-button>
      </template>
      <template v-else>
        <el-button type="primary" size="small" @click="router.push('/login')">
          登录
        </el-button>
        <el-button type="success" size="small" @click="router.push('/register')">
          注册
        </el-button>
      </template>
    </div>
  </el-header>

  <el-main class="main">
    <router-view />
  </el-main>
</el-container>
</el-container>
</template>

<style scoped>
.layout { height: 100vh; }
.aside { border-right: 1px solid var(--el-border-color); }
.brand { font-weight: 600; padding: 16px 12px; }
.header { display: flex; align-items: center; justify-content: space-between; }
.title { font-weight: 600; font-size: 18px; }
.user { display: flex; align-items: center; gap: 8px; }
.username { margin-right: 8px; }
.main { background: var(--el-color-primary-light-9); }
</style>
