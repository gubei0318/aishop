import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import requestAdmin, { getAdminToken, setAdminToken, clearAdminToken } from '@/utils/requestAdmin'
import type { ApiResult } from '@/types'

export interface AdminInfo {
  id: number
  username: string
  nickName: string
  roles: string[]
  permissions: string[]
  menus: Array<{ id: number; menuName: string; path: string; perms: string }>
}

export const useAdminStore = defineStore('admin', () => {
  const token = ref(getAdminToken())
  const info = ref<AdminInfo | null>(null)
  const isLoggedIn = computed(() => Boolean(token.value))

  function hasPermi(perm: string): boolean {
    const perms = info.value?.permissions || []
    return perms.includes('*:*:*') || perms.includes(perm)
  }

  async function fetchInfo() {
    if (!token.value) return null
    const res = (await requestAdmin.get('/admin/auth/info')) as unknown as ApiResult<AdminInfo>
    if (res.code === 200) {
      info.value = res.data
      return info.value
    }
    return null
  }

  function applyToken(nextToken: string) {
    token.value = nextToken
    setAdminToken(nextToken)
  }

  async function logout() {
    try {
      if (token.value) await requestAdmin.post('/admin/auth/logout')
    } catch {
      // ignore
    } finally {
      token.value = ''
      info.value = null
      clearAdminToken()
    }
  }

  return { token, info, isLoggedIn, hasPermi, fetchInfo, applyToken, logout }
})
