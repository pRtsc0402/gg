<script setup lang="ts">
import { onMounted, ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { api, toImageUrl, type Zone, type ZoneDevice, type Species, type SpeciesHint } from '../api/client'

const router = useRouter()
const blocks = ref<ZoneDevice[]>([])
const loading = ref(true)
const zoneIdRef = ref<number | null>(null)
const speciesMap = reactive<Record<number, Species[]>>({})
const hintsMap = reactive<Record<number, SpeciesHint[]>>({})
const dialog = reactive({
  addBlock: false,
  editBlockId: null as number | null,
  addSpeciesDeviceId: null as number | null,
  editSpecies: null as (Species & { deviceId: number }) | null,
})
const blockForm = reactive({ name: '' })
const speciesForm = reactive({
  name: '',
  description: '',
  imageUrl: '',
  tempMin: null as number | null,
  tempMax: null as number | null,
  soilMoistureMin: null as number | null,
  soilMoistureMax: null as number | null,
})
const submitting = ref(false)
const speciesFile = ref<File | null>(null)
function handleSpeciesFileChange(file: any) { speciesFile.value = (file && file.raw) ? file.raw : null }

onMounted(async () => {
  loading.value = true
  try {
    const zones: Zone[] = await api.getZones()
    // 仅匹配蜘蛛/爬虫分区；如果找不到则不兜底到首个分区，避免显示错区数据
    const spider = zones.find(z => (
      typeof z.name === 'string' && (
        z.name.includes('蜘蛛') ||
        z.name.includes('爬虫') ||
        z.name.toLowerCase().includes('spider')
      )
    ))
    const zoneId = spider?.id ?? null
    zoneIdRef.value = zoneId ?? null
    if (zoneId) {
      blocks.value = await api.getZoneDevices(zoneId)
      blocks.value = blocks.value.map(b => ({ ...b, updatedAt: b.updatedAt ? new Date(b.updatedAt).toLocaleString() : '' }))
      await Promise.all(blocks.value.map(async (b) => {
        speciesMap[b.id] = await api.getDeviceSpecies(b.id).catch(() => [])
        hintsMap[b.id] = await api.getDeviceSpeciesHints(b.id).catch(() => [])
      }))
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
  router.push(`/spider/${id}`)
}

function openAddBlock() {
  if (!zoneIdRef.value) return
  blockForm.name = ''
  dialog.addBlock = true
}

async function submitAddBlock() {
  if (!zoneIdRef.value) return
  submitting.value = true
  try {
    await api.createDevice(zoneIdRef.value, { name: blockForm.name })
    blocks.value = await api.getZoneDevices(zoneIdRef.value)
  } finally {
    submitting.value = false
    dialog.addBlock = false
  }
}

function openEditBlock(id: number, name: string) {
  dialog.editBlockId = id
  blockForm.name = name
}

async function submitEditBlock() {
  if (!dialog.editBlockId) return
  submitting.value = true
  try {
    await api.updateDevice(dialog.editBlockId, { name: blockForm.name })
    const idx = blocks.value.findIndex(b => b.id === dialog.editBlockId)
    if (idx >= 0) blocks.value[idx].name = blockForm.name
  } finally {
    submitting.value = false
    dialog.editBlockId = null
  }
}

async function deleteBlock(id: number) {
  submitting.value = true
  try {
    await api.deleteDevice(id)
    blocks.value = blocks.value.filter(b => b.id !== id)
    delete speciesMap[id]
    delete hintsMap[id]
  } finally {
    submitting.value = false
  }
}

function openAddSpecies(deviceId: number) {
  dialog.addSpeciesDeviceId = deviceId
  speciesForm.name = ''
  speciesForm.description = ''
  speciesForm.imageUrl = ''
  speciesForm.tempMin = null
  speciesForm.tempMax = null
  speciesForm.soilMoistureMin = null
  speciesForm.soilMoistureMax = null
}

async function generateRandomSpecies(deviceId: number, count = 3) {
  const names = ['狼蛛', '跳蛛', '金蛛', '捕鸟蛛', '园蜘']
  const descs = ['desc', 'desc', 'desc', 'desc', 'desc']
  for (let i = 0; i < count; i++) {
    const name = `${names[Math.floor(Math.random()*names.length)]} ${Math.floor(Math.random()*100)}`
    const description = descs[Math.floor(Math.random()*descs.length)]
    const imageUrl = `https://picsum.photos/seed/spider_${deviceId}_${Date.now()}_${i}/200/200`
    const s = await api.createDeviceSpecies(deviceId, { name, description, imageUrl })
    speciesMap[deviceId] = [...(speciesMap[deviceId] || []), s]
  }
}

async function submitAddSpecies() {
  if (!dialog.addSpeciesDeviceId) return
  submitting.value = true
  try {
    let s = await api.createDeviceSpecies(dialog.addSpeciesDeviceId, {
      name: speciesForm.name,
      description: speciesForm.description,
      imageUrl: speciesForm.imageUrl,
      tempMin: speciesForm.tempMin ?? undefined,
      tempMax: speciesForm.tempMax ?? undefined,
      soilMoistureMin: speciesForm.soilMoistureMin ?? undefined,
      soilMoistureMax: speciesForm.soilMoistureMax ?? undefined,
    })
    if (speciesFile.value) {
      const up = await api.uploadSpeciesImage(speciesFile.value)
      const updated = await api.updateDeviceSpecies(dialog.addSpeciesDeviceId, s.id, {
        name: s.name,
        description: s.description || '',
        imageUrl: up.url,
        tempMin: speciesForm.tempMin ?? undefined,
        tempMax: speciesForm.tempMax ?? undefined,
        soilMoistureMin: speciesForm.soilMoistureMin ?? undefined,
        soilMoistureMax: speciesForm.soilMoistureMax ?? undefined,
      })
      s = updated
    }
    speciesMap[dialog.addSpeciesDeviceId] = [...(speciesMap[dialog.addSpeciesDeviceId] || []), s]
  } finally {
    submitting.value = false
    dialog.addSpeciesDeviceId = null
    speciesFile.value = null
  }
}

function openEditSpecies(deviceId: number, s: Species) {
  dialog.editSpecies = { ...s, deviceId }
  speciesForm.name = s.name
  speciesForm.description = s.description || ''
  speciesForm.imageUrl = s.imageUrl || ''
  speciesForm.tempMin = (typeof s.tempMin === 'number') ? s.tempMin : null
  speciesForm.tempMax = (typeof s.tempMax === 'number') ? s.tempMax : null
  speciesForm.soilMoistureMin = (typeof s.soilMoistureMin === 'number') ? s.soilMoistureMin : null
  speciesForm.soilMoistureMax = (typeof s.soilMoistureMax === 'number') ? s.soilMoistureMax : null
}

async function submitEditSpecies() {
  const es = dialog.editSpecies
  if (!es) return
  submitting.value = true
  try {
    let imageUrl = speciesForm.imageUrl
    if (speciesFile.value) {
      const up = await api.uploadSpeciesImage(speciesFile.value)
      imageUrl = up.url
    }
    const updated = await api.updateDeviceSpecies(es.deviceId, es.id, {
      name: speciesForm.name,
      description: speciesForm.description,
      imageUrl,
      tempMin: speciesForm.tempMin ?? undefined,
      tempMax: speciesForm.tempMax ?? undefined,
      soilMoistureMin: speciesForm.soilMoistureMin ?? undefined,
      soilMoistureMax: speciesForm.soilMoistureMax ?? undefined,
    })
    speciesMap[es.deviceId] = (speciesMap[es.deviceId] || []).map(x => x.id === es.id ? updated : x)
  } finally {
    submitting.value = false
    dialog.editSpecies = null
    speciesFile.value = null
  }
}

async function deleteSpecies(deviceId: number, speciesId: number) {
  submitting.value = true
  try {
    await api.deleteDeviceSpecies(deviceId, speciesId)
    speciesMap[deviceId] = (speciesMap[deviceId] || []).filter(s => s.id !== speciesId)
  } finally {
    submitting.value = false
  }
}

function hintBy(deviceId: number, speciesId: number): SpeciesHint | undefined {
  return (hintsMap[deviceId] || []).find(h => h.speciesId === speciesId)
}

function statusClass(s: 'ok' | 'low' | 'high' | 'unknown') {
  return s === 'ok' ? 'hint-ok' : s === 'low' ? 'hint-low' : s === 'high' ? 'hint-high' : 'hint-unknown'
}
</script>

<template>
  <el-card>
    <template #header>
      <div class="card-header">
        <span>爬虫区</span>
        <div>
          <el-button type="primary" size="small" @click="openAddBlock" :disabled="!zoneIdRef">新增区块</el-button>
        </div>
      </div>
    </template>

    <el-row :gutter="16">
      <el-col v-for="b in blocks" :key="b.id" :xs="24" :sm="12" :md="8" :lg="6" :xl="6">
        <el-card class="block-card" shadow="hover">
          <div class="block-title">{{ b.name }}</div>
          <div class="block-meta">
            <el-tag :type="b.status === 'online' ? 'success' : 'danger'">
              {{ b.status === 'online' ? '在线' : '在线' }}
            </el-tag>
            <span class="updated">更新{{ b.updatedAt }}</span>
          </div>
          <div class="block-actions">
            <el-button size="small" @click="goDetail(b.id)">详情</el-button>
            <el-button size="small" @click="openEditBlock(b.id, b.name)">编辑区块</el-button>
            <el-popconfirm title="删除区块" @confirm="deleteBlock(b.id)">
              <template #reference><el-button size="small" type="danger">删除区块</el-button></template>
            </el-popconfirm>
          </div>
          <div class="species">
            <div class="species-header">
              <span>种类</span>
              <el-button link size="small" @click="openAddSpecies(b.id)">新增物种</el-button>
              <el-button link size="small" @click="generateRandomSpecies(b.id, 3)">随机</el-button>
            </div>
            <div class="species-list">
              <div v-for="s in speciesMap[b.id] || []" :key="s.id" class="species-item">
                <img v-if="s.imageUrl" :src="toImageUrl(s.imageUrl)" alt="species" />
                <div class="species-text">
                  <div class="name">{{ s.name }} <el-tag type="info" size="small">{{ s.type || 'δ֪' }}</el-tag></div>
                  <div class="desc">{{ s.description }}</div>
                  <div class="env">
                    <span>乱码2{{ s.tempMin != null ? s.tempMin + 'C' : '' }} - {{ s.tempMax != null ? s.tempMax + 'C' : '' }}</span>
                    <span class="sep">11</span>
                    <span>乱码3{{ s.soilMoistureMin != null ? s.soilMoistureMin + '%' : '' }} - {{ s.soilMoistureMax != null ? s.soilMoistureMax + '%' : '' }}</span>
                  </div>
                  <div class="hints" v-if="hintBy(b.id, s.id)">
                    <span :class="statusClass(hintBy(b.id, s.id)!.tempStatus)">{{ hintBy(b.id, s.id)!.tempMessage }}</span>
                    <span class="sep">22</span>
                    <span :class="statusClass(hintBy(b.id, s.id)!.moistureStatus)">{{ hintBy(b.id, s.id)!.moistureMessage }}</span>
                  </div>
                  <div class="hints" v-else>
                    <span class="hint-unknown">33</span>
                  </div>
                  <div class="ops">
                    <el-button size="small" @click="openEditSpecies(b.id, s)">test</el-button>
                    <el-popconfirm title="test" @confirm="deleteSpecies(b.id, s.id)">
                      <template #reference><el-button size="small" type="danger">删除</el-button></template>
                    </el-popconfirm>
                  </div>
                </div>
              </div>
              <div v-if="!(speciesMap[b.id] && speciesMap[b.id].length)" class="empty">乱码1</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!loading && blocks.length === 0" description="乱码4" />
    <el-skeleton v-if="loading" :rows="4" animated />
  </el-card>

  <!-- �������� -->
  <el-dialog v-model="dialog.addBlock" title="乱码5" width="420px" :close-on-click-modal="false">
    <el-form label-width="90px">
      <el-form-item label="乱码6"><el-input v-model="blockForm.name" placeholder="乱码7" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog.addBlock=false">乱码8</el-button>
      <el-button type="primary" :loading="submitting" @click="submitAddBlock">乱码9</el-button>
    </template>
  </el-dialog>
  <!-- �༭���� -->
  <el-dialog v-model="dialog.editBlockId" title="乱码11" width="420px" :close-on-click-modal="false">
    <el-form label-width="90px">
      <el-form-item label="乱码111"><el-input v-model="blockForm.name" /></el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog.editBlockId=null">乱码222</el-button>
      <el-button type="primary" :loading="submitting" @click="submitEditBlock">乱码555</el-button>
    </template>
  </el-dialog>

  <!-- �������� -->
  <el-dialog v-model="dialog.addSpeciesDeviceId" title="乱码777" width="520px" :close-on-click-modal="false">
    <el-form label-width="90px">
      <el-form-item label="名称"><el-input v-model="speciesForm.name" placeholder="乱码34124" /></el-form-item>
      <el-form-item label="简介"><el-input type="textarea" v-model="speciesForm.description" placeholder="乱码12313123" /></el-form-item>
      <el-form-item label="类型">
        <el-input-number v-model="speciesForm.tempMin" :step="0.1" :min="-50" :max="60" placeholder="乱码123123123" />
      </el-form-item>
      <el-form-item label="乱码353">
        <el-input-number v-model="speciesForm.tempMax" :step="0.1" :min="-50" :max="60" placeholder="43434" />
      </el-form-item>
      <el-form-item label="乱码123123">
        <el-input-number v-model="speciesForm.soilMoistureMin" :step="1" :min="0" :max="100" placeholder="4231413" />
      </el-form-item>
      <el-form-item label="乱码5454">
        <el-input-number v-model="speciesForm.soilMoistureMax" :step="1" :min="0" :max="100" placeholder="124124" />
      </el-form-item>
      <el-form-item label="ͼƬURL"><el-input v-model="speciesForm.imageUrl" placeholder="http(s)://localhost:8080" /></el-form-item>
      <el-form-item label="乱码1231">
        <el-upload :auto-upload="false" :limit="1" :show-file-list="true" :on-change="handleSpeciesFileChange">
          <el-button>zxczxc</el-button>
        </el-upload>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog.addSpeciesDeviceId=null">zxcxzc</el-button>
      <el-button type="primary" :loading="submitting" @click="submitAddSpecies">zxczxc</el-button>
    </template>
  </el-dialog>
  <!-- �༭���� -->
  <el-dialog v-model="dialog.editSpecies" title="sadasd" width="520px" :close-on-click-modal="false">
    <el-form label-width="90px">
      <el-form-item label="zxczxc"><el-input v-model="speciesForm.name" /></el-form-item>
      <el-form-item label="ascw"><el-input type="textarea" v-model="speciesForm.description" /></el-form-item>
      <el-form-item label="asdasdasd">
        <el-input-number v-model="speciesForm.tempMin" :step="0.1" :min="-50" :max="60" placeholder="asdsad" />
      </el-form-item>
      <el-form-item label="ssacasa">
        <el-input-number v-model="speciesForm.tempMax" :step="0.1" :min="-50" :max="60" placeholder="cwcwqcqw" />
      </el-form-item>
      <el-form-item label="rgrg">
        <el-input-number v-model="speciesForm.soilMoistureMin" :step="1" :min="0" :max="100" placeholder="thrh" />
      </el-form-item>
      <el-form-item label="wqcxzv">
        <el-input-number v-model="speciesForm.soilMoistureMax" :step="1" :min="0" :max="100" placeholder="ytjhty" />
      </el-form-item>
      <el-form-item label="aswqcb"><el-input v-model="speciesForm.imageUrl" placeholder="http(s)://" /></el-form-item>
      <el-form-item label="asdasw">
        <el-upload :auto-upload="false" :limit="1" :show-file-list="true" :on-change="handleSpeciesFileChange">
          <el-button>wqbyy</el-button>
        </el-upload>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialog.editSpecies=null">wqdqwcvv</el-button>
      <el-button type="primary" :loading="submitting" @click="submitEditSpecies">yujyuju</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.card-header { display: flex; align-items: center; justify-content: space-between; }
.block-card { margin-bottom: 16px; }
.block-title { font-weight: 600; margin-bottom: 8px; }
.block-meta { display: flex; align-items: center; gap: 12px; margin-bottom: 12px; }
.updated { color: var(--el-text-color-secondary); font-size: 12px; }
.block-actions { display:flex; gap:8px; justify-content: flex-end; margin-bottom: 8px; }
.species { margin-top: 8px; }
.species-header { display:flex; justify-content: space-between; align-items:center; font-weight: 600; }
.species-list { display:flex; flex-direction: column; gap: 8px; }
.species-item { display:flex; gap: 8px; border:1px solid var(--el-border-color); border-radius:6px; padding:8px; }
.species-item img { width: 64px; height: 64px; object-fit: cover; border-radius: 4px; }
.species-text { flex:1; }
.species-text .name { font-weight: 600; }
.species-text .desc { font-size: 12px; color: var(--el-text-color-secondary); }
.species-text .hints { margin: 4px 0; font-size: 12px; }
.hint-ok { color: #67C23A; }
.hint-low { color: #E6A23C; }
.hint-high { color: #F56C6C; }
.hint-unknown { color: var(--el-text-color-secondary); }
.empty { font-size: 12px; color: var(--el-text-color-secondary); }
.sep { margin: 0 6px; color: var(--el-text-color-secondary); }
</style>



