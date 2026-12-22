<script setup lang="ts">
import { useSiteConfigStore } from '@/store/siteConfig'
import SafeImage from './SafeImage.vue'

const siteConfig = useSiteConfigStore()
</script>

<template>
  <footer class="store-footer">
    <div class="container footer-grid">
      <div class="footer-brand">
        <div class="brand-row">
          <SafeImage src="/api/v1/public/assets/logo-brand.svg" alt="AI小铺" class="logo" />
          <strong>{{ siteConfig.config.brand_name || 'AI小铺' }}</strong>
        </div>
        <p>面向开发者与创作者的数字工具商城，精选 AI 工具账号与上网流量，官方直供、自动发货、售后无忧。</p>
      </div>
      <div class="footer-contact">
        <h4>联系</h4>
        <ul>
          <li>售卖群：{{ siteConfig.config.qq_group_no }}</li>
          <li>7×24 自动发货</li>
          <li>群内客服 · 售后答疑</li>
        </ul>
      </div>
    </div>
    <div class="footer-bottom">
      <div class="container bottom-inner">
        <span>{{ siteConfig.config.disclaimer_text }}</span>
        <span class="footer-right-meta">
          <router-link to="/admin" class="admin-entry">管理后台</router-link>
          <span>·</span>
          <span>© 2026 {{ siteConfig.config.brand_name || 'AI小铺' }} All Rights Reserved.</span>
        </span>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.store-footer {
  margin-top: 48px;
  background: #fff;
  border-top: 1px solid var(--border-subtle);
}
.footer-grid {
  display: flex;
  justify-content: space-between;
  gap: 32px;
  padding-top: 32px;
  padding-bottom: 24px;
  flex-wrap: wrap;
}
.footer-brand {
  max-width: 440px;
}
.brand-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.logo {
  width: 28px;
  height: 28px;
  border-radius: 8px;
}
.footer-brand p {
  margin: 0;
  font-size: 13px;
  color: var(--text-secondary);
  line-height: 1.7;
}
.footer-contact h4 {
  margin: 0 0 10px;
  font-size: 14px;
}
.footer-contact ul {
  margin: 0;
  padding: 0;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: var(--text-secondary);
}
.footer-bottom {
  border-top: 1px solid var(--border-subtle);
  background: #F9FAFB;
}
.bottom-inner {
  display: flex;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 14px;
  padding-bottom: 14px;
  font-size: 12px;
  color: var(--text-muted);
}
.footer-right-meta {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
.admin-entry:hover {
  color: var(--color-primary);
}
</style>
