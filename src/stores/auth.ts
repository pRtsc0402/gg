import { defineStore } from "pinia";
import { ref } from "vue";
import { api, setAuthToken } from "@/api/client";

export const useAuthStore = defineStore("auth", () => {
  const token = ref<string | null>(localStorage.getItem("auth_token"));
  const username = ref<string | null>(localStorage.getItem("auth_username"));
  const isAdmin = ref<boolean>(false);

  async function login(user: string, pass: string) {
    const res = await api.login(user, pass);
    token.value = res.token;
    username.value = res.username;
    setAuthToken(res.token);
    localStorage.setItem("auth_username", res.username);
    await refreshMe();
  }

  async function register(user: string, pass: string, email?: string) {
    const res = await api.register(user, pass, email);
    token.value = res.token;
    username.value = res.username;
    setAuthToken(res.token);
    localStorage.setItem("auth_username", res.username);
    await refreshMe();
  }

  function logout() {
    token.value = null;
    username.value = null;
    setAuthToken(null);
    isAdmin.value = false;
    localStorage.removeItem("auth_username");
    localStorage.removeItem("auth_is_admin");
  }

  async function refreshMe() {
    if (!token.value) return;
    try {
      const me = await api.me();
      username.value = me.username;
      isAdmin.value = !!me.isAdmin;
      localStorage.setItem("auth_is_admin", String(isAdmin.value));
    } catch {
      logout();
    }
  }

  return { token, username, isAdmin, login, register, logout, refreshMe };
});
