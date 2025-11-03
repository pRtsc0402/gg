<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'

const route = useRoute()
const router = useRouter()

const id = computed(() => String(route.params.id || ''))
const moduleKey = computed(() => route.path.split('/')[1])
const moduleNameMap: Record<string, string> = {
  spider: '爬虫区',
  flower: '花卉区',
  honey: '蜂房区',
}
const moduleName = computed(() => moduleNameMap[ moduleKey.value ] || '模块')

const loading = ref(true)
const temperature = ref<number[]>([])
const humidity = ref<number[]>([])
const soil = ref<number[]>([])
const timestamps = ref<string[]>([])

const tempChartEl = ref<HTMLDivElement | null>(null)
const humChartEl = ref<HTMLDivElement | null>(null)
let tempChart: echarts.ECharts | null = null
let humChart: echarts.ECharts | null = null

import { api } from '../api/client'
import { watch } from 'vue'

const bucket = ref<'5m' | '15m' | '1h'>('5m')
const rangeHours = ref(1)

const zoneIdMap: Record<string, number> = { spider: 3, flower: 1, honey: 2 }

const fetchData = async () => {
  loading.value = true
  try {
    const zoneId = zoneIdMap[moduleKey.value] || 1
    // 最新值
    const latest = await api.getLatestMetrics(zoneId)
    const latestMap = Object.fromEntries(latest.map(m => [m.metric, m]))
    // 历史曲线（按选择的时间范围与桶）
    const to = new Date()
    const from = new Date(to.getTime() - rangeHours.value * 60 * 60 * 1000)
    const toISO = to.toISOString()
    const fromISO = from.toISOString()

    // 查找各指标的传感器
    const [tempSensors, humSensors, soilSensors] = await Promise.all([
      api.getZoneSensors(zoneId, 'temperature'),
      api.getZoneSensors(zoneId, 'humidity'),
      api.getZoneSensors(zoneId, 'soil_moisture'),
    ])
    const tempId = tempSensors[0]?.id
    const humId = humSensors[0]?.id
    const soilId = soilSensors[0]?.id

    const [tempBuckets, humBuckets, soilBuckets] = await Promise.all([
      tempId ? api.getSensorBucketReadings(tempId, fromISO, toISO, bucket.value) : Promise.resolve([]),
      humId ? api.getSensorBucketReadings(humId, fromISO, toISO, bucket.value) : Promise.resolve([]),
      soilId ? api.getSensorBucketReadings(soilId, fromISO, toISO, bucket.value) : Promise.resolve([]),
    ])

    // 统一时间轴为温度桶
    timestamps.value = tempBuckets.map(b => new Date(b.bucketStart).toLocaleTimeString())
    const tsKey = tempBuckets.map(b => b.bucketStart)
    const toMap = (arr: { bucketStart: string; avgValue: number }[]) =>
      Object.fromEntries(arr.map(a => [a.bucketStart, a.avgValue]))
    const humMap = toMap(humBuckets)
    const soilMap = toMap(soilBuckets)
    temperature.value = tempBuckets.map(b => b.avgValue)
    humidity.value = tsKey.map(k => humMap[k] ?? null as unknown as number)
    soil.value = tsKey.map(k => soilMap[k] ?? null as unknown as number)

    // 如果没有桶数据，则用最新值兜底显示
    if (!timestamps.value.length) {
      timestamps.value = [new Date().toLocaleTimeString()]
      temperature.value = latestMap.temperature ? [latestMap.temperature.value] : []
      humidity.value = latestMap.humidity ? [latestMap.humidity.value] : []
      soil.value = latestMap.soil_moisture ? [latestMap.soil_moisture.value] : []
    }
  } catch (e) {
    console.error(e)
    // 后端不可用时的演示数据兜底
    const now = Date.now()
    timestamps.value = Array.from({ length: 12 }, (_, i) => new Date(now - (11 - i) * 300_000).toLocaleTimeString())
    temperature.value = Array.from({ length: 12 }, () => 18 + Math.round(Math.random() * 8))
    humidity.value = Array.from({ length: 12 }, () => 40 + Math.round(Math.random() * 40))
    soil.value = Array.from({ length: 12 }, () => 20 + Math.round(Math.random() * 30))
  } finally {
    loading.value = false
  }
}

const renderCharts = () => {
  if (tempChartEl.value) {
    tempChart = echarts.init(tempChartEl.value)
    tempChart.setOption({
      title: { text: '温度变化 (°C)' },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', data: timestamps.value },
      yAxis: { type: 'value' },
      series: [{ type: 'line', data: temperature.value, smooth: true }],
    })
  }
  if (humChartEl.value) {
    humChart = echarts.init(humChartEl.value)
    humChart.setOption({
      title: { text: '湿度与土壤湿度' },
      tooltip: { trigger: 'axis' },
      legend: { data: ['湿度(%)', '土壤湿度(%)'] },
      xAxis: { type: 'category', data: timestamps.value },
      yAxis: [{ type: 'value' }, { type: 'value' }],
      series: [
        { name: '湿度(%)', type: 'bar', data: humidity.value },
        { name: '土壤湿度(%)', type: 'line', yAxisIndex: 1, data: soil.value, smooth: true },
      ],
    })
  }
}

onMounted(async () => {
  await fetchData()
  renderCharts()
})

watch([bucket, rangeHours], async () => {
  await fetchData()
  renderCharts()
})

onBeforeUnmount(() => {
  tempChart?.dispose()
  humChart?.dispose()
})

const goBack = () => {
  router.push(`/${moduleKey.value}`)
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="header">
        <div class="title">{{ moduleName }} Block {{ id }} 详情</div>
        <div class="controls">
          <el-select v-model="bucket" style="width: 120px; margin-right: 12px">
            <el-option label="5分钟" value="5m" />
            <el-option label="15分钟" value="15m" />
            <el-option label="1小时" value="1h" />
          </el-select>
          <el-input-number v-model="rangeHours" :min="1" :max="24" :step="1" />
          <span style="margin-left:8px">小时</span>
        </div>
        <el-button @click="goBack">返回列表</el-button>
      </div>
    </template>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <div ref="tempChartEl" class="chart" />
      </el-col>
      <el-col :xs="24" :lg="12">
        <div ref="humChartEl" class="chart" />
      </el-col>
    </el-row>

    <el-divider>传感器数据</el-divider>
    <el-row :gutter="12" class="sensor-list">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never"><strong>温度</strong>：{{ temperature.at(-1) }} °C</el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never"><strong>湿度</strong>：{{ humidity.at(-1) }} %</el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never"><strong>土壤湿度</strong>：{{ soil.at(-1) }} %</el-card>
      </el-col>
    </el-row>

    <el-skeleton v-if="loading" :rows="6" animated />
  </el-card>
</template>

<style scoped>
.header { display: flex; align-items: center; justify-content: space-between; }
.title { font-weight: 600; }
.controls { display: flex; align-items: center; }
.chart { width: 100%; height: 320px; background: #fff; }
.sensor-list :deep(.el-card) { margin-bottom: 12px; }
</style>
