import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import requestMember, { getMemberToken, setMemberToken, clearMemberToken } from '@/utils/requestMember'
import type { ApiResult } from '@/types'

export const useMemberStore = defineStore('member', () => {
  const token = ref(getMemberToken())
  const user = ref<{ id: number; username: string } | null>(null)
  const isLoggedIn = computed(() => Boolean(token.value))

  async function fetchInfo() {
    if (!token.value) return null
    try {
      const res = (await requestMember.get('/auth/info')) as unknown as ApiResult<{ id: number; username: string }>
      if (res.code === 200) {
        user.value = res.data
        return user.value
      }
    } catch {
      logoutLocal()
    }
    return null
  }

  function applyAuth(nextToken: string, nextUser: { id: number; username: string }) {
    token.value = nextToken
    user.value = nextUser
    setMemberToken(nextToken)
  }

  async function logout() {
    try {
      if (token.value) await requestMember.post('/auth/logout')
    } catch {
      // ignore
    } finally {
      logoutLocal()
    }
  }

  function logoutLocal() {
    token.value = ''
    user.value = null
    clearMemberToken()
  }

  return { token, user, isLoggedIn, fetchInfo, applyAuth, logout }
})
