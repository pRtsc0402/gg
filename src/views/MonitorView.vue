<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, watch } from 'vue'
import * as echarts from 'echarts'
import { api, type ZoneAvg } from '../api/client'

const tempChartEl = ref<HTMLDivElement | null>(null)
const humChartEl = ref<HTMLDivElement | null>(null)
const soilChartEl = ref<HTMLDivElement | null>(null)
let tempChart: echarts.ECharts | null = null
let humChart: echarts.ECharts | null = null
let soilChart: echarts.ECharts | null = null

const loading = ref(true)
const modules = ref<string[]>([])

// view controls
const viewMode = ref<'single' | 'monthly'>('single')
const rangePreset = ref<'24h' | '7d' | '30d' | '90d'>('24h')

// single view data
const avgTemp = ref<number[]>([])
const avgHum = ref<number[]>([])
const avgSoil = ref<number[]>([])

// monthly compare data
const months = ref<{ label: string; from: string; to: string }[]>([
  { label: '2025-07', from: '2025-07-01T00:00:00.000Z', to: '2025-07-31T23:59:59.999Z' },
  { label: '2025-08', from: '2025-08-01T00:00:00.000Z', to: '2025-08-31T23:59:59.999Z' },
  { label: '2025-09', from: '2025-09-01T00:00:00.000Z', to: '2025-09-30T23:59:59.999Z' },
])
const seriesTemp = ref<echarts.SeriesOption[]>([])
const seriesHum = ref<echarts.SeriesOption[]>([])
const seriesSoil = ref<echarts.SeriesOption[]>([])

function computeRange(preset: '24h' | '7d' | '30d' | '90d') {
  const to = new Date()
  const map: Record<typeof rangePreset.value, number> = { '24h': 24, '7d': 24 * 7, '30d': 24 * 30, '90d': 24 * 90 }
  const from = new Date(to.getTime() - map[preset] * 60 * 60 * 1000)
  return { from: from.toISOString(), to: to.toISOString() }
}

const fetchSingle = async () => {
  const { from, to } = computeRange(rangePreset.value)
  const data: ZoneAvg[] = await api.getZoneAverages(from, to)
  modules.value = data.map(d => d.zoneName)
  avgTemp.value = data.map(d => d.avgTemp ?? 0)
  avgHum.value = data.map(d => d.avgHum ?? 0)
  avgSoil.value = data.map(d => d.avgSoil ?? 0)
}

const fetchMonthly = async () => {
  const zoneSet = new Set<string>()
  const monthData: Record<string, ZoneAvg[]> = {}
  for (const m of months.value) {
    const data: ZoneAvg[] = await api.getZoneAverages(m.from, m.to)
    monthData[m.label] = data
    data.forEach(d => zoneSet.add(d.zoneName))
  }
  modules.value = Array.from(zoneSet)
  // build series per month aligned by zone order
  const makeSeries = (metric: 'avgTemp' | 'avgHum' | 'avgSoil', type: 'line' | 'bar') => {
    return months.value.map(m => {
      const map = new Map<string, number>()
      monthData[m.label].forEach(d => map.set(d.zoneName, (d as any)[metric] ?? 0))
      return {
        name: m.label,
        type,
        data: modules.value.map(z => map.get(z) ?? 0),
        smooth: type === 'line',
      } as echarts.SeriesOption
    })
  }
  seriesTemp.value = makeSeries('avgTemp', 'line')
  seriesHum.value = makeSeries('avgHum', 'bar')
  seriesSoil.value = makeSeries('avgSoil', 'bar')
}

const fetchMonitorData = async () => {
  loading.value = true
  try {
    if (viewMode.value === 'single') await fetchSingle()
    else await fetchMonthly()
    renderCharts()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const renderCharts = () => {
  if (tempChartEl.value) {
    tempChart?.dispose()
    tempChart = echarts.init(tempChartEl.value)
    const series = viewMode.value === 'single'
      ? [{ type: 'line', data: avgTemp.value, smooth: true }]
      : seriesTemp.value
    tempChart.setOption({
      title: { text: viewMode.value === 'single' ? '各模块平均温度 (°C)' : '各模块温度月度对比 (°C)' },
      tooltip: { trigger: 'axis' },
      legend: viewMode.value === 'single' ? undefined : { data: months.value.map(m => m.label) },
      xAxis: { type: 'category', data: modules.value },
      yAxis: { type: 'value' },
      series,
    })
  }
  if (humChartEl.value) {
    humChart?.dispose()
    humChart = echarts.init(humChartEl.value)
    const series = viewMode.value === 'single'
      ? [{ type: 'bar', data: avgHum.value }]
      : seriesHum.value
    humChart.setOption({
      title: { text: viewMode.value === 'single' ? '各模块平均湿度 (%)' : '各模块湿度月度对比 (%)' },
      tooltip: { trigger: 'axis' },
      legend: viewMode.value === 'single' ? undefined : { data: months.value.map(m => m.label) },
      xAxis: { type: 'category', data: modules.value },
      yAxis: { type: 'value' },
      series,
    })
  }
  if (soilChartEl.value) {
    soilChart?.dispose()
    soilChart = echarts.init(soilChartEl.value)
    const series = viewMode.value === 'single'
      ? [{ type: 'bar', data: avgSoil.value }]
      : seriesSoil.value
    soilChart.setOption({
      title: { text: viewMode.value === 'single' ? '各模块平均土壤湿度 (%)' : '各模块土壤湿度月度对比 (%)' },
      tooltip: { trigger: 'axis' },
      legend: viewMode.value === 'single' ? undefined : { data: months.value.map(m => m.label) },
      xAxis: { type: 'category', data: modules.value },
      yAxis: { type: 'value' },
      series,
    })
  }
}

watch([viewMode, rangePreset], () => { fetchMonitorData() })

onMounted(async () => {
  await fetchMonitorData()
})

onBeforeUnmount(() => {
  tempChart?.dispose()
  humChart?.dispose()
  soilChart?.dispose()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">📊 数据监控区</div>
    </template>
    <el-form inline label-width="100px" class="toolbar">
      <el-form-item label="视图">
        <el-select v-model="viewMode" style="width:180px">
          <el-option label="单区间平均" value="single" />
          <el-option label="月度对比（7-9月）" value="monthly" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="viewMode==='single'" label="时间范围">
        <el-select v-model="rangePreset" style="width:180px">
          <el-option label="24小时" value="24h" />
          <el-option label="7天" value="7d" />
          <el-option label="30天" value="30d" />
          <el-option label="90天" value="90d" />
        </el-select>
      </el-form-item>
    </el-form>
    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <div ref="tempChartEl" class="chart" />
      </el-col>
      <el-col :xs="24" :lg="12">
        <div ref="humChartEl" class="chart" />
      </el-col>
      <el-col :xs="24" :lg="24">
        <div ref="soilChartEl" class="chart" />
      </el-col>
    </el-row>
    <el-skeleton v-if="loading" :rows="6" animated />
  </el-card>
</template>

<style scoped>
.card-header { font-weight: 600; }
.toolbar { margin-bottom: 8px; }
.chart { width: 100%; height: 320px; background: #fff; }
</style>