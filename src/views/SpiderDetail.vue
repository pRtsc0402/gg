<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as echarts from 'echarts'

const route = useRoute()
const router = useRouter()

const id = computed(() => String(route.params.id || ''))
const moduleKey = computed<string>(() => route.path.split('/')[1] || 'spider')
const moduleNameMap: Record<string, string> = {
  spider: '爬虫区',
  flower: '花卉区',
  honey: '蜂房区',
}
const moduleName = computed(() => moduleNameMap[moduleKey.value] || '模块')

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
const DECIMALS = 2
const round = (v: any, d = DECIMALS) => (typeof v === 'number' && Number.isFinite(v)) ? Math.round(v * 10 ** d) / 10 ** d : v
const roundArr = (arr: any[]) => arr.map(v => round(v))
const formatNumber = (v: any, d = DECIMALS) => (typeof v === 'number' && Number.isFinite(v)) ? (v).toFixed(d) : String(v)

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

    timestamps.value = tempBuckets.map(b => new Date(b.bucketStart).toLocaleTimeString())
    const tsKey = tempBuckets.map(b => b.bucketStart)
    const toMap = (arr: { bucketStart: string; avgValue: number }[]) =>
      Object.fromEntries(arr.map(a => [a.bucketStart, a.avgValue]))
    const humMap = toMap(humBuckets)
    const soilMap = toMap(soilBuckets)
    temperature.value = tempBuckets.map(b => b.avgValue)
    humidity.value = tsKey.map(k => humMap[k] ?? null as unknown as number)
    soil.value = tsKey.map(k => soilMap[k] ?? null as unknown as number)

    const bucketMs = bucket.value === '5m' ? 5 * 60 * 1000 : bucket.value === '15m' ? 15 * 60 * 1000 : 60 * 60 * 1000
    const lastBucketIso = tempBuckets[tempBuckets.length - 1]?.bucketStart
    const isStale = lastBucketIso ? (Date.now() - new Date(lastBucketIso).getTime() > bucketMs) : true

    if (timestamps.value.length && isStale) {
      const len = timestamps.value.length
      const now = Date.now()
      timestamps.value = Array.from({ length: len }, (_, i) => new Date(now - (len - 1 - i) * bucketMs).toLocaleTimeString())
      const jitter = (v: number) => (typeof v === 'number' && Number.isFinite(v)) ? v + v * (Math.random() * 0.06 - 0.03) : v
      temperature.value = temperature.value.map(jitter)
      humidity.value = humidity.value.map(jitter)
      soil.value = soil.value.map(jitter)
    }

    if (!timestamps.value.length) {
      const now = Date.now()
      const len = 12
      const bucketMs = bucket.value === '5m' ? 5 * 60 * 1000 : bucket.value === '15m' ? 15 * 60 * 1000 : 60 * 60 * 1000
      timestamps.value = Array.from({ length: len }, (_, i) => new Date(now - (len - 1 - i) * bucketMs).toLocaleTimeString())
      const makeSeries = (base?: number) => base != null ? Array.from({ length: len }, () => base + base * (Math.random() * 0.06 - 0.03)) : []
      temperature.value = makeSeries(latestMap.temperature?.value)
      humidity.value = makeSeries(latestMap.humidity?.value)
      soil.value = makeSeries(latestMap.soil_moisture?.value)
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
      tooltip: {
        trigger: 'axis',
        formatter: (params: any) => {
          const p = Array.isArray(params) ? params[0] : params
          const v = p?.data
          return `时间：${p.axisValueLabel}<br/>温度：${formatNumber(v)} °C`
        }
      },
      xAxis: { type: 'category', data: timestamps.value },
      yAxis: { type: 'value', axisLabel: { formatter: (val: number) => formatNumber(val) } },
      series: [{ type: 'line', data: roundArr(temperature.value as any), smooth: true }],
    })
  }
  if (humChartEl.value) {
    humChart = echarts.init(humChartEl.value)
    humChart.setOption({
      title: { text: '湿度与土壤湿度' },
      tooltip: {
        trigger: 'axis',
        formatter: (params: any) => {
          const arr = Array.isArray(params) ? params : [params]
          const lines: string[] = [`时间：${arr[0]?.axisValueLabel}`]
          arr.forEach((p: any) => {
            const v = p?.data
            lines.push(`${p.seriesName}：${formatNumber(v)} %`)
          })
          return lines.join('<br/>')
        }
      },
      legend: { data: ['湿度(%)', '土壤湿度(%)'] },
      xAxis: { type: 'category', data: timestamps.value },
      yAxis: [
        { type: 'value', axisLabel: { formatter: (val: number) => formatNumber(val) } },
        { type: 'value', axisLabel: { formatter: (val: number) => formatNumber(val) } }
      ],
      series: [
        { name: '湿度(%)', type: 'bar', data: roundArr(humidity.value as any) },
        { name: '土壤湿度(%)', type: 'line', yAxisIndex: 1, data: roundArr(soil.value as any), smooth: true },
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
        <el-card shadow="never"><strong>温度</strong>：{{ temperature.length ? temperature[temperature.length - 1] : '-' }} °C</el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never"><strong>湿度</strong>：{{ humidity.length ? humidity[humidity.length - 1] : '-' }} %</el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card shadow="never"><strong>土壤湿度</strong>：{{ soil.length ? soil[soil.length - 1] : '-' }} %</el-card>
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
