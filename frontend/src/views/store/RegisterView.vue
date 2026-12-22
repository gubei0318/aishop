<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { storeApi } from '@/api/store'
import { useMemberStore } from '@/store/member'
import { useToast } from '@/composables/useToast'
import type { CaptchaVO } from '@/types'
import SafeImage from '@/components/store/SafeImage.vue'

const router = useRouter()
const memberStore = useMemberStore()
const toast = useToast()

const username = ref('')
const password = ref('')
const captcha = ref<CaptchaVO | null>(null)
const captchaCode = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function refreshCaptcha() {
  const res = await storeApi.captcha()
  if (res.code === 200) {
    captcha.value = res.data
    captchaCode.value = ''
  }
}

async function handleSubmit() {
  errorMsg.value = ''
  if (!captcha.value) return
  loading.value = true
  try {
    const res = await storeApi.register({
      username: username.value.trim(),
      password: password.value,
      captchaId: captcha.value.captchaId,
      captchaCode: captchaCode.value.trim(),
    })
    if (res.code !== 200) {
      errorMsg.value = res.msg
      await refreshCaptcha()
      return
    }
    memberStore.applyAuth(res.data.token, res.data.user)
    toast.show('注册成功')
    router.push('/')
  } catch (e: any) {
    errorMsg.value = e.message
    await refreshCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(refreshCaptcha)
</script>

<template>
  <div class="auth-split">
    <div class="auth-brand">
      <SafeImage src="/api/v1/public/assets/logo-brand.svg" alt="AI小铺" class="brand-logo" />
      <h2>加入 AI小铺</h2>
      <p>创建账号后即可管理本人订单、参与任务大厅提交与返现审核。</p>
    </div>

    <div class="auth-form-panel">
      <form class="auth-card" @submit.prevent="handleSubmit">
        <h1>注册账号</h1>
        <p class="sub">创建账号后即可下单</p>

        <div class="field-group">
          <label for="reg-username">用户名</label>
          <input id="reg-username" v-model="username" class="field-input" type="text" autocomplete="username" minlength="3" maxlength="32" pattern="[a-zA-Z0-9_]{3,32}" required placeholder="3-32 位字母/数字/下划线" />
        </div>
        <div class="field-group">
          <label for="reg-password">密码</label>
          <input id="reg-password" v-model="password" class="field-input" type="password" autocomplete="new-password" minlength="6" maxlength="32" required placeholder="6-32 位密码" />
        </div>
        <div class="field-group">
          <label for="reg-captcha">验证码</label>
          <div class="captcha-row">
            <input id="reg-captcha" v-model="captchaCode" class="field-input" type="text" maxlength="6" autocomplete="off" required placeholder="请输入验证码" />
            <button v-if="captcha" type="button" class="captcha-btn" aria-label="点击刷新验证码" @click="refreshCaptcha">
              <img :src="captcha.imageBase64" alt="验证码" />
            </button>
          </div>
        </div>
        <p v-if="errorMsg" class="field-error" role="alert">{{ errorMsg }}</p>
        <button type="submit" class="btn-primary full" :disabled="loading">{{ loading ? '注册中…' : '注册' }}</button>
        <p class="switch-line">已有账号？<router-link to="/login">去登录</router-link></p>
      </form>
    </div>
  </div>
</template>

<style scoped>
.auth-split { display: grid; grid-template-columns: 1fr 1fr; min-height: 78vh; }
.auth-brand { background: var(--bg-auth-blush); display: flex; flex-direction: column; justify-content: center; align-items: center; padding: 48px; text-align: center; }
.brand-logo { width: 64px; height: 64px; border-radius: 16px; margin-bottom: 18px; }
.auth-brand h2 { margin: 0 0 10px; font-size: 28px; }
.auth-brand p { margin: 0; max-width: 340px; font-size: 14px; color: var(--text-secondary); line-height: 1.7; }
.auth-form-panel { display: flex; justify-content: center; align-items: center; background: #fff; padding: 36px 24px; }
.auth-card { width: 100%; max-width: 380px; }
.auth-card h1 { margin: 0 0 6px; font-size: 24px; }
.sub { margin: 0 0 22px; font-size: 13px; color: var(--text-muted); }
.captcha-row { display: flex; gap: 10px; align-items: center; }
.captcha-row input { flex: 1; }
.captcha-btn { padding: 0; border: 1px solid var(--border-subtle); border-radius: 8px; overflow: hidden; background: #fff; }
.captcha-btn img { display: block; height: 42px; width: 120px; }
.full { width: 100%; margin-top: 6px; }
.switch-line { margin-top: 16px; text-align: center; font-size: 13px; color: var(--text-secondary); }
.switch-line a { color: var(--color-primary); font-weight: 600; }
@media (max-width: 820px) {
  .auth-split { grid-template-columns: 1fr; }
  .auth-brand { padding: 28px 20px; }
}
</style>
