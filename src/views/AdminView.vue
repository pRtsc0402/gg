<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '@/api/client'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Zone } from '@/api/client'

type UserRow = { id: number; username: string; email?: string; createdAt?: string }
type DeviceRow = { id: number; name: string; model?: string; serialNo?: string; isActive?: boolean; zoneId?: number; zoneName?: string }

const loading = ref(false)
const users = ref<UserRow[]>([])
const devices = ref<DeviceRow[]>([])
const zones = ref<Zone[]>([])

const createVisible = ref(false)
const creating = ref(false)
const newDeviceZoneId = ref<number | null>(null)
const newDeviceName = ref('')
const newDeviceModel = ref('')
const newDeviceSerialNo = ref('')
const newDeviceActive = ref(true)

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

async function fetchZones() {
  try {
    zones.value = await api.getZones()
  } catch (e: any) {
    ElMessage.error(e?.message || '获取分区列表失败')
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

async function removeDevice(row: DeviceRow) {
  try {
    await ElMessageBox.confirm(`确认删除设备 ${row.name} ?`, '提示', { type: 'warning' })
    await api.deleteDevice(row.id)
    devices.value = devices.value.filter(d => d.id !== row.id)
    ElMessage.success('已删除')
  } catch (e: any) {
    if (e !== 'cancel') ElMessage.error(e?.message || '删除失败')
  }
}

// 已移除设备启用/停用交互，保留只读显示或后续可隐藏该列

function openCreateDevice() {
  newDeviceZoneId.value = zones.value.length ? zones.value[0].id : null
  newDeviceName.value = ''
  newDeviceModel.value = ''
  newDeviceSerialNo.value = ''
  newDeviceActive.value = true
  createVisible.value = true
}

async function submitCreateDevice() {
  if (!newDeviceZoneId.value) {
    ElMessage.warning('请选择分区')
    return
  }
  if (!newDeviceName.value.trim()) {
    ElMessage.warning('请输入设备名称')
    return
  }
  creating.value = true
  try {
    await api.createDevice(newDeviceZoneId.value, {
      name: newDeviceName.value.trim(),
      model: newDeviceModel.value.trim() || undefined,
      serialNo: newDeviceSerialNo.value.trim() || undefined,
      isActive: newDeviceActive.value,
    })
    createVisible.value = false
    await fetchDevices()
    ElMessage.success('设备已创建')
  } catch (e: any) {
    ElMessage.error(e?.message || '创建设备失败')
  } finally {
    creating.value = false
  }
}

onMounted(async () => {
  await fetchUsers()
  await fetchZones()
  await fetchDevices()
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
    
    <div style="display:flex; align-items:center; justify-content:space-between; margin-top:16px;">
      <h3>设备列表</h3>
      <el-button type="primary" @click="openCreateDevice">新增设备</el-button>
    </div>
    <el-table :data="devices" style="width:100%">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="name" label="名称" />
      <el-table-column prop="model" label="型号" />
      <el-table-column prop="serialNo" label="序列号" />
      <el-table-column prop="isActive" label="启用" width="120">
        <template #default="{ row }">
          <el-tag :type="row.isActive ? 'success' : 'info'">{{ row.isActive ? '启用' : '停用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="zoneName" label="所属分区" />
      <el-table-column label="操作" width="160">
        <template #default="{ row }">
          <el-button size="small" type="danger" @click="removeDevice(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <el-dialog v-model="createVisible" title="新增设备" width="520px">
      <el-form label-width="100px">
        <el-form-item label="分区">
          <el-select v-model="newDeviceZoneId" placeholder="选择分区" style="width:100%">
            <el-option v-for="z in zones" :key="z.id" :label="z.name" :value="z.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="名称">
          <el-input v-model="newDeviceName" placeholder="设备名称" />
        </el-form-item>
        <el-form-item label="型号">
          <el-input v-model="newDeviceModel" placeholder="可选" />
        </el-form-item>
        <el-form-item label="序列号">
          <el-input v-model="newDeviceSerialNo" placeholder="可选" />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="newDeviceActive" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreateDevice">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
  
</template>

<style scoped>
.card-header { font-weight: 600; }
</style>