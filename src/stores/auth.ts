import { defineStore } from 'pinia'
import { ref } from 'vue'
import { api, setAuthToken } from '../api/client'

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem('auth_token'))
  const username = ref<string | null>(localStorage.getItem('auth_username'))

  function setSession(t: string | null, u?: string | null) {
    token.value = t
    setAuthToken(t)
    if (u) {
      username.value = u
      localStorage.setItem('auth_username', u)
    }
    if (!t) {
      localStorage.removeItem('auth_username')
    }
  }

  async function register(user: string, pass: string, email?: string) {
    const resp = await api.register(user, pass, email)
    setSession(resp.token, resp.username)
    return resp
  }

  async function login(user: string, pass: string) {
    const resp = await api.login(user, pass)
    setSession(resp.token, resp.username)
    return resp
  }

  async function fetchMe() {
    return api.me()
  }

  function logout() {
    setSession(null)
  }

  return { token, username, register, login, fetchMe, logout }
})