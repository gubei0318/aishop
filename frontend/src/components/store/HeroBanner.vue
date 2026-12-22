<script setup lang="ts">
import type { TickerItem } from '@/types'

defineProps<{ ticker: TickerItem[] }>()

function scrollToProducts() {
  document.getElementById('product-list')?.scrollIntoView({ behavior: 'smooth' })
}
</script>

<template>
  <section class="hero-section">
    <div class="container hero-card">
      <div class="hero-left">
        <div class="hero-eyebrow">一站式数字商品自动发货平台</div>
        <h1>精选 <span class="accent">AI 工具账号</span><br />让选购变得更简单</h1>
        <p class="hero-desc">覆盖 Cursor、Codex、ChatGPT 等主流 AI 工具与高速流量套餐。官方直供、下单即发、安全稳定、售后无忧。</p>
        <button type="button" class="btn-primary btn-pill hero-cta" @click="scrollToProducts">立即选购</button>
      </div>
      <div class="hero-right" aria-label="AI小铺服务示意">
        <div class="trust-grid">
          <div class="trust-badge"><span class="dot green" /> 自动发货</div>
          <div class="trust-badge"><span class="dot blue" /> 安全可靠</div>
          <div class="trust-badge"><span class="dot orange" /> 官方合作</div>
          <div class="trust-badge"><span class="dot red" /> 售后无忧</div>
        </div>
      </div>
    </div>

    <div v-if="ticker.length" class="container">
      <div class="ticker-bar" aria-label="实时成交播报">
        <span class="ticker-label"><i class="live-dot" /> 实时成交</span>
        <div class="ticker-viewport">
          <div class="ticker-track">
            <span v-for="(item, idx) in [...ticker, ...ticker]" :key="`${item.id}-${idx}`" class="ticker-item">
              <b>{{ item.maskedBuyer }}</b> {{ item.actionText }} <strong>{{ item.productName }}</strong>
              <em v-if="item.detailTag">{{ item.detailTag }}</em>
            </span>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.hero-section {
  padding-top: 20px;
}
.hero-card {
  display: grid;
  grid-template-columns: 1.25fr 0.75fr;
  gap: 24px;
  align-items: center;
  background: linear-gradient(120deg, #FFFFFF 0%, #FFF5F6 100%);
  border: 1px solid #FEE2E2;
  border-radius: 20px;
  padding: 36px 40px;
  box-shadow: var(--shadow-card);
}
.hero-eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  color: var(--color-primary);
  background: var(--color-primary-soft);
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  margin-bottom: 14px;
}
.hero-left h1 {
  margin: 0 0 12px;
  font-size: clamp(26px, 3vw, 38px);
  line-height: 1.2;
  font-weight: 800;
  letter-spacing: -0.02em;
}
.hero-left .accent {
  color: var(--color-primary);
}
.hero-desc {
  margin: 0 0 22px;
  font-size: 14px;
  line-height: 1.7;
  color: var(--text-secondary);
  max-width: 520px;
}
.hero-cta {
  padding: 11px 28px;
  font-size: 15px;
}
.hero-right {
  display: flex;
  justify-content: center;
}
.trust-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
  width: 100%;
  max-width: 300px;
}
.trust-badge {
  display: flex;
  align-items: center;
  gap: 8px;
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: 12px;
  padding: 14px 16px;
  font-size: 14px;
  font-weight: 600;
  box-shadow: 0 4px 12px rgba(17, 24, 39, 0.04);
}
.dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
}
.dot.green { background: var(--color-success); }
.dot.blue { background: var(--color-info); }
.dot.orange { background: var(--color-warn); }
.dot.red { background: var(--color-primary); }

.ticker-bar {
  margin-top: 12px;
  display: flex;
  align-items: center;
  gap: 12px;
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-pill);
  padding: 8px 16px;
  overflow: hidden;
}
.ticker-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 700;
  color: var(--color-primary);
  background: var(--color-primary-soft);
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  white-space: nowrap;
  flex-shrink: 0;
}
.live-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--color-primary);
}
.ticker-viewport {
  overflow: hidden;
  flex: 1;
}
.ticker-track {
  display: flex;
  gap: 32px;
  width: max-content;
  animation: marquee 28s linear infinite;
}
.ticker-item {
  font-size: 13px;
  color: var(--text-secondary);
  white-space: nowrap;
}
.ticker-item strong {
  color: var(--text-primary);
}
.ticker-item em {
  font-style: normal;
  margin-left: 6px;
  font-size: 11px;
  padding: 1px 6px;
  border-radius: 4px;
  background: var(--color-success-soft);
  color: var(--color-success);
}
@keyframes marquee {
  0% { transform: translateX(0); }
  100% { transform: translateX(-50%); }
}
@media (prefers-reduced-motion: reduce) {
  .ticker-track { animation: none; }
}
@media (max-width: 900px) {
  .hero-card {
    grid-template-columns: 1fr;
    padding: 24px 20px;
  }
  .trust-grid {
    max-width: none;
  }
}
</style>
