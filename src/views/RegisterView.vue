<script setup lang="ts">
import { ref } from "vue";
import { useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const username = ref("");
const email = ref("");
const password = ref("");
const loading = ref(false);
const error = ref("");

const router = useRouter();
const auth = useAuthStore();

async function onSubmit() {
  error.value = "";
  loading.value = true;
  try {
    await auth.register(username.value, password.value, email.value || undefined);
    router.replace("/home");
  } catch (e: any) {
    error.value = e?.message || "注册失败";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <div style="max-width: 360px; margin: 40px auto;">
    <el-card>
      <h2>注册</h2>
      <el-form @submit.prevent="onSubmit">
        <el-form-item label="用户名">
          <el-input v-model="username" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="email" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="password" type="password" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="onSubmit">注册</el-button>
        </el-form-item>
        <el-alert v-if="error" type="error" :title="error" show-icon />
      </el-form>
    </el-card>
  </div>
</template>
