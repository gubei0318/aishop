<script setup lang="ts">
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElContainer, ElAside, ElHeader, ElMain, ElButton } from 'element-plus'
import 'element-plus/dist/index.css'
import '@/assets/styles/admin.css'
import { useAdminStore } from '@/store/admin'
import SafeImage from '@/components/store/SafeImage.vue'

const route = useRoute()
const router = useRouter()
const adminStore = useAdminStore()

const navs = [
  { title: '销售数据看板', path: '/admin/dashboard', perm: 'dashboard:view', icon: '📊' },
  { title: '商品与分类', path: '/admin/catalog', perm: 'product:list', icon: '🛍️' },
  { title: '卡密库存池', path: '/admin/cards', perm: 'card:list', icon: '🔐' },
  { title: '订单管理', path: '/admin/orders', perm: 'order:list', icon: '🧾' },
  { title: '任务与返现', path: '/admin/tasks', perm: 'task:manage', icon: '🎯' },
  { title: '站点配置', path: '/admin/config', perm: 'config:edit', icon: '⚙️' },
  { title: '权限与日志', path: '/admin/system', perm: 'sys:user', icon: '🛡️' },
]

async function handleLogout() {
  await adminStore.logout()
  router.push('/admin/login')
}

onMounted(async () => {
  if (!adminStore.info) {
    try {
      await adminStore.fetchInfo()
    } catch {
      router.push('/admin/login')
    }
  }
})
</script>

<template>
  <ElContainer class="admin-shell aishop-admin-theme">
    <ElAside width="224px" class="admin-aside">
      <div class="aside-brand">
        <SafeImage src="/api/v1/public/assets/logo-brand.svg" alt="AI小铺" class="brand-icon" />
        <div class="brand-meta">
          <strong>AI小铺</strong>
          <span>运营管理中心</span>
        </div>
      </div>

      <nav class="aside-nav" aria-label="后台导航">
        <router-link
          v-for="item in navs.filter((n) => adminStore.hasPermi(n.perm))"
          :key="item.path"
          :to="item.path"
          :class="['aside-link', { active: route.path === item.path }]"
        >
          <span class="nav-ico" aria-hidden="true">{{ item.icon }}</span>
          <span>{{ item.title }}</span>
        </router-link>
      </nav>

      <div class="aside-footer">
        <router-link to="/" class="back-store-btn">返回前台商城 ↗</router-link>
      </div>
    </ElAside>

    <ElContainer>
      <ElHeader class="admin-header">
        <div class="header-left">
          <span class="page-badge">AI SMART STORE · ADMIN</span>
        </div>
        <div class="header-right">
          <span class="operator-pill">{{ adminStore.info?.nickName || adminStore.info?.username }}</span>
          <ElButton size="small" round @click="handleLogout">退出登录</ElButton>
        </div>
      </ElHeader>

      <ElMain class="admin-main">
        <router-view />
      </ElMain>
    </ElContainer>
  </ElContainer>
</template>

<style scoped>
.admin-shell {
  min-height: 100vh;
  background: #F7F8FA;
}
.admin-aside {
  background: #FFFFFF;
  border-right: 1px solid #E5E7EB;
  display: flex;
  flex-direction: column;
  position: sticky;
  top: 0;
  height: 100vh;
}
.aside-brand {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 18px;
  border-bottom: 1px solid #F3F4F6;
}
.brand-icon {
  width: 34px;
  height: 34px;
  border-radius: 10px;
}
.brand-meta {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}
.brand-meta strong {
  font-size: 15px;
  font-weight: 800;
  color: #111827;
}
.brand-meta span {
  font-size: 11px;
  color: #9CA3AF;
}
.aside-nav {
  flex: 1;
  padding: 14px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  overflow-y: auto;
}
.aside-link {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  color: #4B5563;
  transition: background 0.15s ease, color 0.15s ease;
}
.aside-link:hover {
  background: #F9FAFB;
  color: #111827;
}
.aside-link.active {
  background: #FFF1F2;
  color: #D9001B;
  font-weight: 700;
}
.nav-ico {
  font-size: 15px;
}
.aside-footer {
  padding: 14px 12px;
  border-top: 1px solid #F3F4F6;
}
.back-store-btn {
  display: block;
  text-align: center;
  padding: 9px 12px;
  border-radius: 9999px;
  border: 1px solid #FECDD3;
  background: #FFF1F2;
  color: #D9001B;
  font-size: 13px;
  font-weight: 600;
}
.admin-header {
  height: 64px;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid #E5E7EB;
  display: flex;
  align-items: center;
  justify-content: space-between;
  position: sticky;
  top: 0;
  z-index: 20;
}
.page-badge {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  color: #9CA3AF;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 10px;
}
.operator-pill {
  background: #FFF1F2;
  color: #D9001B;
  border-radius: 9999px;
  padding: 4px 12px;
  font-size: 12px;
  font-weight: 600;
}
.admin-main {
  background: #F7F8FA;
  padding: 20px 24px 36px;
}
</style>
