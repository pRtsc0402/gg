import { defineStore } from "pinia";
import { ref } from "vue";
import { api, setAuthToken } from "@/api/client";

export const useAuthStore = defineStore("auth", () => {
  const token = ref<string | null>(localStorage.getItem("auth_token"));
  const username = ref<string | null>(null);

  async function login(user: string, pass: string) {
    const res = await api.login(user, pass);
    token.value = res.token;
    username.value = res.username;
    setAuthToken(res.token);
  }

  async function register(user: string, pass: string, email?: string) {
    const res = await api.register(user, pass, email);
    token.value = res.token;
    username.value = res.username;
    setAuthToken(res.token);
  }

  function logout() {
    token.value = null;
    username.value = null;
    setAuthToken(null);
  }

  async function refreshMe() {
    if (!token.value) return;
    try {
      const me = await api.me();
      username.value = me.username;
    } catch {
      logout();
    }
  }

  return { token, username, login, register, logout, refreshMe };
});
