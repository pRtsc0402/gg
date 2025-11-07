<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/api/client'
import { ElMessage, ElMessageBox } from 'element-plus'

type UserRow = { id: number; username: string; email?: string; createdAt?: string }
type DeviceRow = { id: number; name: string; model?: string; serialNo?: string; isActive?: boolean; zoneId?: number; zoneName?: string }
type SensorRow = { id: number; metric: string; unit: string; isActive?: boolean; deviceId?: number; deviceName?: string; zoneId?: number; zoneName?: string }

const loading = ref(false)
const users = ref<UserRow[]>([])
const devices = ref<DeviceRow[]>([])
const sensors = ref<SensorRow[]>([])

async function fetchUsers() {
  loading.value = true
  try {
    users.value = await api.listUsers()
  } catch (e: any) {
    ElMessage.error(e?.message || '获取用户列表失败')
  } finally {
    loading.value = false
  }
}

async function fetchDevices() {
  try {
    devices.value = await api.listAllDevices()
  } catch (e: any) {
    ElMessage.error(e?.message || '获取设备列表失败')
  }
}

async function fetchSensors() {
  try {
    sensors.value = await api.listAllSensors()
  } catch (e: any) {
    ElMessage.error(e?.message || '获取传感器列表失败')
  }
}

async function removeUser(row: UserRow) {
  try {
    await ElMessageBox.confirm(`确认删除用户 ${row.username} ?`, '提示', { type: 'warning' })
    await api.deleteUser(row.id)
    users.value = users.value.filter(u => u.id !== row.id)
    ElMessage.success('已删除')
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
  }
}

onMounted(async () => {
  await fetchUsers()
  await fetchDevices()
  await fetchSensors()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">👑 管理员面板</div>
    </template>
    <h3>用户列表</h3>
    <el-table :data="users" v-loading="loading" style="width:100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="username" label="用户名" />
      <el-table-column prop="email" label="邮箱" />
      <el-table-column prop="createdAt" label="创建时间" />
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="removeUser(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <h3 style="margin-top:16px;">设备列表</h3>
    <el-table :data="devices" style="width:100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="model" label="型号" />
      <el-table-column prop="serialNo" label="序列号" />
      <el-table-column prop="isActive" label="启用" width="100">
        <template #default="{ row }">
          <el-tag :type="row.isActive ? 'success' : 'info'">{{ row.isActive ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="zoneName" label="所属分区" />
    </el-table>

    <h3 style="margin-top:16px;">传感器列表</h3>
    <el-table :data="sensors" style="width:100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="metric" label="指标" />
      <el-table-column prop="unit" label="单位" width="100" />
      <el-table-column prop="isActive" label="启用" width="100">
        <template #default="{ row }">
          <el-tag :type="row.isActive ? 'success' : 'info'">{{ row.isActive ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="deviceName" label="所属设备" />
      <el-table-column prop="zoneName" label="所属分区" />
    </el-table>
  </el-card>
  
</template>

<style scoped>
.card-header { font-weight: 600; }
</style>