<script setup lang="ts">
import { ref } from "vue";
import { useRouter, useRoute } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const username = ref("");
const password = ref("");
const loading = ref(false);
const error = ref("");

const router = useRouter();
const route = useRoute();
const auth = useAuthStore();

async function onSubmit() {
  error.value = "";
  loading.value = true;
  try {
    await auth.login(username.value, password.value);
    const redirect = (route.query.redirect as string) || "/home";
    router.replace(redirect);
  } catch (e: any) {
    error.value = e?.message || "登录失败";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="max-width: 360px; margin: 40px auto;">
    <el-card>
      <h2>登录</h2>
      <el-form @submit.prevent="onSubmit">
        <el-form-item label="用户名">
          <el-input v-model="username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" type="password" autocomplete="current-password" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="onSubmit">登录</el-button>
          <el-button type="success" link @click="router.push('/register')" style="margin-left:8px;">没有账号？去注册</el-button>
        </el-form-item>
        <el-alert v-if="error" type="error" :title="error" show-icon />
      </el-form>
    </el-card>
  </div>
</template>
