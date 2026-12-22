<script setup lang="ts">
import { ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSiteConfigStore } from '@/store/siteConfig'
import { useMemberStore } from '@/store/member'
import SafeImage from './SafeImage.vue'

const emit = defineEmits<{ (e: 'lookup', phone: string): void }>()

const route = useRoute()
const router = useRouter()
const siteConfig = useSiteConfigStore()
const memberStore = useMemberStore()

const drawerOpen = ref(false)
const phoneInput = ref('')

const navItems = [
  { label: '首页', to: '/' },
  { label: 'AI工具账号', to: '/ai-tools' },
  { label: '任务大厅', to: '/task-hall' },
  { label: '上网流量', to: '/network' },
]

function isActive(to: string) {
  if (to === '/') return route.path === '/'
  return route.path.startsWith(to)
}

function submitLookup() {
  const cleaned = phoneInput.value.replace(/\D/g, '').slice(0, 11)
  phoneInput.value = cleaned
  emit('lookup', cleaned)
}

async function handleLogout() {
  await memberStore.logout()
  drawerOpen.value = false
  router.push('/')
}
</script>

<template>
  <header class="store-header">
    <div class="container header-inner">
      <div class="header-main-row">
        <router-link to="/" class="brand-link">
          <SafeImage src="/api/v1/public/assets/logo-brand.svg" alt="AI小铺 Logo" class="brand-logo" />
          <div class="brand-text">
            <strong>{{ siteConfig.config.brand_name || 'AI小铺' }}</strong>
            <span>AI SMART STORE</span>
          </div>
        </router-link>

        <nav class="desktop-nav" aria-label="主导航">
          <router-link
            v-for="item in navItems"
            :key="item.to"
            :to="item.to"
            :class="['nav-item', { active: isActive(item.to) }]"
          >
            {{ item.label }}
          </router-link>
          <a
            :href="siteConfig.config.external_sms_url || 'https://codexbox.cn/'"
            target="_blank"
            rel="noopener noreferrer"
            class="nav-item"
          >
            自助接码 ↗
          </a>
        </nav>

        <search class="desktop-search">
          <form class="order-search-form" @submit.prevent="submitLookup">
            <label for="header-phone-desktop" class="sr-only">输入手机号查询订单</label>
            <input
              id="header-phone-desktop"
              v-model="phoneInput"
              type="text"
              inputmode="numeric"
              maxlength="11"
              autocomplete="off"
              autocorrect="off"
              autocapitalize="none"
              spellcheck="false"
              placeholder="输入手机号查询订单"
            />
            <button type="submit" class="btn-primary">查询</button>
          </form>
        </search>

        <div class="header-actions">
          <span class="group-pill">售卖群：{{ siteConfig.config.qq_group_no }}</span>
          <template v-if="memberStore.isLoggedIn">
            <button type="button" class="auth-btn ghost" @click="handleLogout">
              {{ memberStore.user?.username || '会员' }} · 退出
            </button>
          </template>
          <router-link v-else to="/login" class="btn-primary auth-btn">登录</router-link>

          <button
            type="button"
            class="menu-toggle"
            aria-label="打开菜单"
            :aria-expanded="drawerOpen"
            aria-controls="mobile-drawer"
            @click="drawerOpen = !drawerOpen"
          >
            <span class="bar" />
            <span class="bar" />
            <span class="bar" />
          </button>
        </div>
      </div>

      <search class="mobile-search">
        <form class="order-search-form full" @submit.prevent="submitLookup">
          <label for="header-phone-mobile" class="sr-only">输入手机号查询订单</label>
          <input
            id="header-phone-mobile"
            v-model="phoneInput"
            type="text"
            inputmode="numeric"
            maxlength="11"
            autocomplete="off"
            placeholder="输入手机号查询订单"
          />
          <button type="submit" class="btn-primary">查询</button>
        </form>
      </search>
    </div>

    <nav v-show="drawerOpen" id="mobile-drawer" class="mobile-drawer" aria-label="移动端菜单">
      <div class="container drawer-inner">
        <router-link
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          :class="['drawer-link', { active: isActive(item.to) }]"
          @click="drawerOpen = false"
        >
          {{ item.label }}
        </router-link>
        <a
          :href="siteConfig.config.external_sms_url || 'https://codexbox.cn/'"
          target="_blank"
          rel="noopener noreferrer"
          class="drawer-link"
          @click="drawerOpen = false"
        >
          自助接码 ↗
        </a>
        <div class="drawer-group">售卖群：{{ siteConfig.config.qq_group_no }}</div>
      </div>
    </nav>
  </header>
</template>

<style scoped>
.store-header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.96);
  backdrop-filter: blur(8px);
  border-bottom: 1px solid var(--border-subtle);
}
.header-inner {
  padding-top: 10px;
  padding-bottom: 10px;
}
.header-main-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
}
.brand-link {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.brand-logo {
  width: 36px;
  height: 36px;
  border-radius: 10px;
}
.brand-text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
}
.brand-text strong {
  font-size: 16px;
  font-weight: 800;
  color: var(--text-primary);
}
.brand-text span {
  font-size: 9px;
  letter-spacing: 0.08em;
  color: var(--text-muted);
}
.desktop-nav {
  display: flex;
  align-items: center;
  gap: 6px;
}
.nav-item {
  padding: 7px 12px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-secondary);
  white-space: nowrap;
}
.nav-item:hover {
  color: var(--color-primary);
  background: var(--color-primary-soft);
}
.nav-item.active {
  color: var(--color-primary);
  font-weight: 700;
  background: var(--color-primary-soft);
}
.order-search-form {
  display: flex;
  align-items: center;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-pill);
  background: #F9FAFB;
  padding: 2px 2px 2px 12px;
}
.order-search-form input {
  border: none;
  background: transparent;
  outline: none;
  font-size: 13px;
  width: 155px;
  color: var(--text-primary);
}
.order-search-form button {
  padding: 6px 14px;
  border-radius: var(--radius-pill);
  font-size: 13px;
  white-space: nowrap;
}
.order-search-form.full {
  width: 100%;
}
.order-search-form.full input {
  flex: 1;
  width: auto;
  min-width: 0;
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}
.group-pill {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  padding: 5px 10px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}
.auth-btn {
  padding: 7px 14px;
  font-size: 13px;
  white-space: nowrap;
}
.auth-btn.ghost {
  background: #fff;
  color: var(--text-primary);
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
}
.menu-toggle {
  display: none;
  flex-direction: column;
  justify-content: center;
  gap: 4px;
  width: 36px;
  height: 36px;
  padding: 8px;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  background: #fff;
}
.menu-toggle .bar {
  display: block;
  width: 100%;
  height: 2px;
  background: var(--text-primary);
  border-radius: 2px;
}
.mobile-search {
  display: none;
  margin-top: 10px;
}
.mobile-drawer {
  display: none;
  border-top: 1px solid var(--border-subtle);
  background: #fff;
}
.drawer-inner {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding-top: 12px;
  padding-bottom: 14px;
}
.drawer-link {
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 15px;
  font-weight: 500;
}
.drawer-link.active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-weight: 700;
}
.drawer-group {
  margin-top: 6px;
  padding: 8px 12px;
  background: var(--color-primary-soft);
  color: var(--color-primary);
  border-radius: var(--radius-pill);
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}

@media (max-width: 1199px) {
  .desktop-nav, .desktop-search, .group-pill {
    display: none;
  }
  .menu-toggle {
    display: flex;
  }
  .mobile-search, .mobile-drawer {
    display: block;
  }
}
</style>
