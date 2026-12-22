<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElForm, ElFormItem, ElInput, ElButton, ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'
import '@/assets/styles/admin.css'
import { adminApi } from '@/api/admin'
import { useAdminStore } from '@/store/admin'
import type { CaptchaVO } from '@/types'
import SafeImage from '@/components/store/SafeImage.vue'

const router = useRouter()
const adminStore = useAdminStore()

const form = ref({ username: '', password: '', captchaCode: '' })
const captcha = ref<CaptchaVO | null>(null)
const loading = ref(false)

async function refreshCaptcha() {
  const res = await adminApi.captcha()
  if (res.code === 200) {
    captcha.value = res.data
    form.value.captchaCode = ''
  }
}

async function handleLogin() {
  if (!captcha.value) return
  loading.value = true
  try {
    const res = await adminApi.login({
      username: form.value.username.trim(),
      password: form.value.password,
      captchaId: captcha.value.captchaId,
      captchaCode: form.value.captchaCode.trim(),
    })
    if (res.code !== 200) {
      ElMessage.error(res.msg)
      await refreshCaptcha()
      return
    }
    adminStore.applyToken(res.data.token)
    await adminStore.fetchInfo()
    router.push('/admin/dashboard')
  } catch (e: any) {
    ElMessage.error(e.message)
    await refreshCaptcha()
  } finally {
    loading.value = false
  }
}

onMounted(refreshCaptcha)
</script>

<template>
  <div class="admin-auth-split aishop-admin-theme">
    <div class="admin-brand-panel">
      <SafeImage src="/api/v1/public/assets/logo-brand.svg" alt="AI小铺 Logo" class="brand-logo" />
      <h2>AI小铺 · 运营管理后台</h2>
      <p>实时掌握店铺销售数量、成交趋势、分类占比与卡密库存状态，与前台商城同源一体。</p>
      <div class="feature-pills">
        <span>销量可视化统计</span>
        <span>卡密加密库存</span>
        <span>自动发货监控</span>
      </div>
    </div>

    <div class="admin-form-panel">
      <div class="login-card">
        <h1>管理员登录</h1>
        <p class="sub">独立安全认证域 · 仅限授权运营人员</p>
        <ElForm label-position="top" @submit.prevent="handleLogin">
          <ElFormItem label="管理员账号">
            <ElInput v-model="form.username" size="large" placeholder="请输入管理员账号" />
          </ElFormItem>
          <ElFormItem label="密码">
            <ElInput v-model="form.password" size="large" type="password" show-password placeholder="请输入密码" />
          </ElFormItem>
          <ElFormItem label="图形验证码">
            <div class="cap-row">
              <ElInput v-model="form.captchaCode" size="large" placeholder="请输入验证码" />
              <img v-if="captcha" :src="captcha.imageBase64" alt="验证码" class="cap-img" @click="refreshCaptcha" />
            </div>
          </ElFormItem>
          <ElButton type="primary" size="large" native-type="submit" :loading="loading" class="submit-btn">
            登录管理后台
          </ElButton>
        </ElForm>
        <div class="back-link"><router-link to="/">← 返回 AI小铺前台商城</router-link></div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.admin-auth-split {
  display: grid;
  grid-template-columns: 1fr 1fr;
  min-height: 100vh;
}
.admin-brand-panel {
  background: var(--bg-auth-blush);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px;
  text-align: center;
}
.brand-logo {
  width: 72px;
  height: 72px;
  border-radius: 18px;
  margin-bottom: 20px;
  box-shadow: 0 10px 28px rgba(217, 0, 27, 0.18);
}
.admin-brand-panel h2 {
  margin: 0 0 12px;
  font-size: 28px;
  font-weight: 800;
  color: #111827;
}
.admin-brand-panel p {
  margin: 0 0 24px;
  max-width: 380px;
  font-size: 14px;
  line-height: 1.7;
  color: #4B5563;
}
.feature-pills {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 8px;
}
.feature-pills span {
  background: rgba(255, 255, 255, 0.85);
  color: #D9001B;
  border: 1px solid #FECDD3;
  padding: 5px 12px;
  border-radius: 9999px;
  font-size: 12px;
  font-weight: 600;
}
.admin-form-panel {
  background: #FFFFFF;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 36px 24px;
}
.login-card {
  width: 100%;
  max-width: 380px;
}
.login-card h1 {
  margin: 0 0 6px;
  font-size: 24px;
  font-weight: 800;
  color: #111827;
}
.sub {
  margin: 0 0 24px;
  font-size: 13px;
  color: #9CA3AF;
}
.cap-row {
  display: flex;
  gap: 10px;
  align-items: center;
  width: 100%;
}
.cap-img {
  height: 40px;
  width: 118px;
  border-radius: 8px;
  cursor: pointer;
  border: 1px solid #E5E7EB;
  flex-shrink: 0;
}
.submit-btn {
  width: 100%;
  font-weight: 700;
  margin-top: 4px;
}
.back-link {
  margin-top: 18px;
  text-align: center;
  font-size: 13px;
  color: #6B7280;
}
.back-link a:hover {
  color: #D9001B;
}
@media (max-width: 820px) {
  .admin-auth-split {
    grid-template-columns: 1fr;
  }
  .admin-brand-panel {
    padding: 32px 20px;
  }
}
</style>
