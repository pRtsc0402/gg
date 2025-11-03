<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { api, type Zone, type ZoneDevice } from '../api/client'

const router = useRouter()
const blocks = ref<ZoneDevice[]>([])
const loading = ref(true)

onMounted(async () => {
  loading.value = true
  try {
    const zones: Zone[] = await api.getZones()
    const flower = zones.find(z => z.name.includes('花卉'))
    const zoneId = flower?.id
    if (zoneId) {
      blocks.value = await api.getZoneDevices(zoneId)
      blocks.value = blocks.value.map(b => ({ ...b, updatedAt: b.updatedAt ? new Date(b.updatedAt).toLocaleString() : '' }))
    } else {
      blocks.value = []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

const goDetail = (id: number) => {
  router.push(`/flower/${id}`)
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>🌸 花卉区</span>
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