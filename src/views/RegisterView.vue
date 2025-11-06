<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

type FormModel = { username: string; email: string; password: string; confirm: string; captcha: string }

const router = useRouter()
const auth = useAuthStore()
const formRef = ref()
const form = reactive<FormModel>({ username: '', email: '', password: '', confirm: '', captcha: '' })
const loading = ref(false)
const error = ref<string | null>(null)

// 规则：用户名 3-32，密码 6-64，确认密码相同，验证码匹配
const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度 3-32 个字符', trigger: 'blur' }
  ],
  email: [
    { type: 'email', message: '邮箱格式不正确', trigger: ['blur', 'change'] }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度 6-64 个字符', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: (_: any, __: any, cb: any) => {
        if (form.confirm !== form.password) cb(new Error('两次输入的密码不一致'))
        else cb()
      }, trigger: 'blur' }
  ],
  captcha: [
    { required: true, message: '请输入验证码', trigger: 'blur' },
  ]
} as const

// 简单图形验证码
const canvasRef = ref<HTMLCanvasElement | null>(null)
const captchaText = ref('')
function genText() {
  const chars = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789'
  let s = ''
  for (let i = 0; i < 5; i++) s += chars[Math.floor(Math.random() * chars.length)]
  return s
}
function drawCaptcha() {
  const c = canvasRef.value
  if (!c) return
  const w = 120, h = 40
  c.width = w; c.height = h
  const ctx = c.getContext('2d')!
  // 背景
  ctx.fillStyle = '#f5f7fa'
  ctx.fillRect(0, 0, w, h)
  // 随机文本
  captchaText.value = genText()
  ctx.font = 'bold 24px sans-serif'
  ctx.fillStyle = '#333'
  const xStart = 10
  for (let i = 0; i < captchaText.value.length; i++) {
    const ch = captchaText.value[i]
    const x = xStart + i * 20 + Math.random() * 4
    const y = 26 + Math.random() * 6
    const angle = (Math.random() - 0.5) * 0.6
    ctx.save()
    ctx.translate(x, y)
    ctx.rotate(angle)
    ctx.fillText(ch ?? '', 0, 0)
    ctx.restore()
  }
  // 干扰线
  for (let i = 0; i < 6; i++) {
    ctx.strokeStyle = `rgba(${Math.random()*255|0},${Math.random()*255|0},${Math.random()*255|0},0.6)`
    ctx.beginPath()
    ctx.moveTo(Math.random()*w, Math.random()*h)
    ctx.lineTo(Math.random()*w, Math.random()*h)
    ctx.stroke()
  }
  // 噪点
  for (let i = 0; i < 50; i++) {
    ctx.fillStyle = `rgba(0,0,0,${Math.random()})`
    ctx.fillRect(Math.random()*w, Math.random()*h, 1, 1)
  }
}
function refreshCaptcha() { drawCaptcha() }

onMounted(() => { drawCaptcha() })

async function submit() {
  error.value = null
  // 表单校验
  const ok = await (formRef.value as any)?.validate?.().catch(() => false)
  if (!ok) return
  // 验证码校验（不区分大小写）
  if (form.captcha.trim().toUpperCase() !== captchaText.value.toUpperCase()) {
    error.value = '验证码错误'
    refreshCaptcha()
    return
  }
  loading.value = true
  try {
    await auth.register(form.username.trim(), form.password, form.email.trim() || undefined)
    router.replace('/home')
  } catch (e: any) {
    error.value = e?.message || '注册失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="auth-container">
    <el-card class="auth-card" shadow="never">
      <template #header>
        <div class="title">用户注册</div>
      </template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" @submit.prevent>
        <el-form-item label="用户名" prop="username">
          <el-input v-model="form.username" placeholder="3-32 个字符" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="可选邮箱" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" placeholder="6-64 个字符" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="form.confirm" type="password" placeholder="再次输入密码" />
        </el-form-item>
        <el-form-item label="验证码" prop="captcha">
          <el-row :gutter="8" align="middle" style="width:100%">
            <el-col :span="12">
              <el-input v-model="form.captcha" placeholder="输入右侧验证码" />
            </el-col>
            <el-col :span="8" style="text-align:center">
              <canvas ref="canvasRef" class="captcha-canvas" @click="refreshCaptcha" title="点击刷新"></canvas>
            </el-col>
            <el-col :span="4">
              <el-button size="small" @click="refreshCaptcha">刷新</el-button>
            </el-col>
          </el-row>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="submit">注册</el-button>
          <el-button link @click="router.push('/login')">已有账号？去登录</el-button>
        </el-form-item>
        <el-alert v-if="error" type="error" :title="error" show-icon />
      </el-form>
    </el-card>
  </div>
  </template>

<style scoped>
.auth-container { display: flex; justify-content: center; padding: 40px 12px; }
.auth-card { width: 520px; }
.title { font-weight: 600; }
.captcha-canvas { width: 120px; height: 40px; border: 1px solid var(--el-border-color); cursor: pointer; }
</style>