<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

type Block = { id: number; name: string; status: 'online' | 'offline'; updatedAt: string }

const router = useRouter()
const blocks = ref<Block[]>([])
const loading = ref(true)

onMounted(() => {
  setTimeout(() => {
    const now = new Date()
    blocks.value = Array.from({ length: 8 }, (_, i) => ({
      id: i + 1,
      name: `爬虫区 Block ${i + 1}`,
      status: Math.random() > 0.2 ? 'online' : 'offline',
      updatedAt: new Date(now.getTime() - (i * 3600_000)).toLocaleString(),
    }))
    loading.value = false
  }, 500)
})

const goDetail = (id: number) => {
  router.push(`/spider/${id}`)
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>🕷️ 爬虫区</span>
      </div>
    </template>

    <el-row :gutter="16">
      <el-col v-for="b in blocks" :key="b.id" :xs="24" :sm="12" :md="8" :lg="6" :xl="6">
        <el-card class="block-card" shadow="hover">
          <div class="block-title">{{ b.name }}</div>
          <div class="block-meta">
            <el-tag :type="b.status === 'online' ? 'success' : 'danger'">
              {{ b.status === 'online' ? '在线' : '离线' }}
            </el-tag>
            <span class="updated">最近更新时间：{{ b.updatedAt }}</span>
          </div>
          <div class="block-actions">
            <el-button type="primary" @click="goDetail(b.id)">进入详情</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!loading && blocks.length === 0" description="暂无数据" />
    <el-skeleton v-if="loading" :rows="4" animated />
  </el-card>
</template>

<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; }
.block-card { margin-bottom: 16px; }
.block-title { font-weight: 600; margin-bottom: 8px; }
.block-meta { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.updated { color: var(--el-text-color-secondary); font-size: 12px; }
.block-actions { text-align: right; }
</style>