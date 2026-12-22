import axios from 'axios'

const MEMBER_TOKEN_KEY = 'member_token'

export function getMemberToken(): string {
  return localStorage.getItem(MEMBER_TOKEN_KEY) || ''
}

export function setMemberToken(token: string) {
  localStorage.setItem(MEMBER_TOKEN_KEY, token)
}

export function clearMemberToken() {
  localStorage.removeItem(MEMBER_TOKEN_KEY)
}

const requestMember = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api/v1',
  timeout: 20000,
})

requestMember.interceptors.request.use((config) => {
  const token = getMemberToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

requestMember.interceptors.response.use(
  (res) => res.data,
  (err) => {
    const msg = err?.response?.data?.msg || err.message || '网络请求异常'
    return Promise.reject(new Error(msg))
  }
)

export default requestMember
