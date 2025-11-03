<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref } from 'vue'
import * as echarts from 'echarts'
import { api, type ZoneAvg } from '../api/client'

const tempChartEl = ref<HTMLDivElement | null>(null)
const humChartEl = ref<HTMLDivElement | null>(null)
let tempChart: echarts.ECharts | null = null
let humChart: echarts.ECharts | null = null

const loading = ref(true)
const modules = ref<string[]>([])
const avgTemp = ref<number[]>([])
const avgHum = ref<number[]>([])

const fetchMonitorData = async () => {
  loading.value = true
  try {
    const to = new Date()
    const from = new Date(to.getTime() - 24 * 60 * 60 * 1000)
    const data: ZoneAvg[] = await api.getZoneAverages(from.toISOString(), to.toISOString())
    modules.value = data.map(d => d.zoneName)
    avgTemp.value = data.map(d => d.avgTemp ?? 0)
    avgHum.value = data.map(d => d.avgHum ?? 0)
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const renderCharts = () => {
  if (tempChartEl.value) {
    tempChart = echarts.init(tempChartEl.value)
    tempChart.setOption({
      title: { text: '各模块平均温度 (°C)' },
      tooltip: {},
      xAxis: { type: 'category', data: modules.value },
      yAxis: { type: 'value' },
      series: [{ type: 'line', data: avgTemp.value, smooth: true }],
    })
  }
  if (humChartEl.value) {
    humChart = echarts.init(humChartEl.value)
    humChart.setOption({
      title: { text: '各模块平均湿度 (%)' },
      tooltip: {},
      xAxis: { type: 'category', data: modules.value },
      yAxis: { type: 'value' },
      series: [{ type: 'bar', data: avgHum.value }],
    })
  }
}

onMounted(async () => {
  await fetchMonitorData()
  renderCharts()
})

onBeforeUnmount(() => {
  tempChart?.dispose()
  humChart?.dispose()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">📊 数据监控区</div>
    </template>
    <el-row :gutter="16">
      <el-col :xs="24" :lg="12">
        <div ref="tempChartEl" class="chart" />
      </el-col>
      <el-col :xs="24" :lg="12">
        <div ref="humChartEl" class="chart" />
      </el-col>
    </el-row>
    <el-skeleton v-if="loading" :rows="6" animated />
  </el-card>
</template>

<style scoped>
.card-header { font-weight: 600; }
.chart { width: 100%; height: 320px; background: #fff; }
</style>