<script setup lang="ts">
import { computed } from 'vue'
import type { ProductCardItem } from '@/types'
import SafeImage from './SafeImage.vue'

const props = defineProps<{ product: ProductCardItem }>()
const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number): void }>()

const soldOut = computed(() => (props.product.availableStock ?? 0) <= 0)
const regionKey = computed(() => {
  const r = (props.product.region || '').trim()
  if (r.includes('中国') && !r.includes('香港')) return 'cn'
  if (r.includes('香港')) return 'hk'
  if (r.includes('美国') || r.toLowerCase().includes('us')) return 'us'
  return 'global'
})
const stockState = computed(() => {
  const stock = props.product.availableStock ?? 0
  if (stock <= 0) return { label: '已售罄', cls: 'stock-out' }
  if (stock >= 20) return { label: '库存充足', cls: 'stock-ok' }
  if (stock <= 10) return { label: `库存 ${stock}`, cls: 'stock-low' }
  return { label: `库存 ${stock}`, cls: 'stock-normal' }
})
</script>

<template>
  <article class="product-card account-card brand-apple">
    <header class="account-head">
      <SafeImage
        :src="product.iconUrl || '/api/v1/public/assets/icons/apple.svg'"
        alt="Apple ID"
        class="apple-icon"
      />
      <div class="head-meta">
        <span class="apple-eyebrow">Apple ID</span>
        <h3>账号信息</h3>
      </div>
      <span class="apple-pill">独享账号</span>
    </header>

    <div class="account-body">
      <div class="region-row">
        <span class="flag-wrap" :data-region="regionKey" aria-hidden="true">
          <!-- China -->
          <svg v-if="regionKey === 'cn'" viewBox="0 0 24 24" width="22" height="22">
            <circle cx="12" cy="12" r="12" fill="#DE2910" />
            <polygon points="7.5,5.6 8.3,8.1 10.9,8.1 8.8,9.6 9.6,12.1 7.5,10.6 5.4,12.1 6.2,9.6 4.1,8.1 6.7,8.1" fill="#FFDE00" />
            <circle cx="13.2" cy="5.5" r="0.95" fill="#FFDE00" />
            <circle cx="15.2" cy="7.5" r="0.95" fill="#FFDE00" />
            <circle cx="15.2" cy="10.2" r="0.95" fill="#FFDE00" />
            <circle cx="13.2" cy="12.2" r="0.95" fill="#FFDE00" />
          </svg>
          <!-- Hong Kong -->
          <svg v-else-if="regionKey === 'hk'" viewBox="0 0 24 24" width="22" height="22">
            <circle cx="12" cy="12" r="12" fill="#DE2910" />
            <g fill="#FFFFFF" transform="translate(12 12)">
              <ellipse rx="2.1" ry="4.4" transform="rotate(0) translate(0 -4.2)" />
              <ellipse rx="2.1" ry="4.4" transform="rotate(72) translate(0 -4.2)" />
              <ellipse rx="2.1" ry="4.4" transform="rotate(144) translate(0 -4.2)" />
              <ellipse rx="2.1" ry="4.4" transform="rotate(216) translate(0 -4.2)" />
              <ellipse rx="2.1" ry="4.4" transform="rotate(288) translate(0 -4.2)" />
              <circle r="1.4" fill="#DE2910" />
            </g>
          </svg>
          <!-- United States -->
          <svg v-else-if="regionKey === 'us'" viewBox="0 0 24 24" width="22" height="22">
            <defs>
              <clipPath id="us-flag-clip">
                <circle cx="12" cy="12" r="12" />
              </clipPath>
            </defs>
            <g clip-path="url(#us-flag-clip)">
              <rect width="24" height="24" fill="#FFFFFF" />
              <rect y="0" width="24" height="2.4" fill="#B22234" />
              <rect y="4.8" width="24" height="2.4" fill="#B22234" />
              <rect y="9.6" width="24" height="2.4" fill="#B22234" />
              <rect y="14.4" width="24" height="2.4" fill="#B22234" />
              <rect y="19.2" width="24" height="2.4" fill="#B22234" />
              <rect width="11.5" height="12" fill="#3C3B6E" />
              <circle cx="3" cy="3" r="0.85" fill="#FFFFFF" />
              <circle cx="6.2" cy="3" r="0.85" fill="#FFFFFF" />
              <circle cx="9.2" cy="3" r="0.85" fill="#FFFFFF" />
              <circle cx="4.6" cy="6" r="0.85" fill="#FFFFFF" />
              <circle cx="7.7" cy="6" r="0.85" fill="#FFFFFF" />
              <circle cx="3" cy="9" r="0.85" fill="#FFFFFF" />
              <circle cx="6.2" cy="9" r="0.85" fill="#FFFFFF" />
              <circle cx="9.2" cy="9" r="0.85" fill="#FFFFFF" />
            </g>
          </svg>
          <!-- Global fallback -->
          <svg v-else viewBox="0 0 24 24" width="22" height="22">
            <circle cx="12" cy="12" r="11" fill="#F5F5F7" stroke="#D1D1D6" stroke-width="1.5" />
            <ellipse cx="12" cy="12" rx="5" ry="10.5" fill="none" stroke="#6E6E73" stroke-width="1.2" />
            <line x1="1.8" y1="12" x2="22.2" y2="12" stroke="#6E6E73" stroke-width="1.2" />
          </svg>
        </span>
        <span>账号地区：<strong>{{ product.region || '通用' }}</strong></span>
      </div>

      <div class="fields">
        <div class="field-row">
          <span class="field-label">账号</span>
          <span class="masked">••••••••</span>
        </div>
        <div class="field-row">
          <span class="field-label">密码</span>
          <span class="masked">••••••••</span>
        </div>
      </div>
    </div>

    <footer class="account-footer">
      <div class="stat-price-row">
        <div class="meta-col">
          <span class="sales">已售 {{ product.salesCount }}</span>
          <span class="stock" :class="stockState.cls">{{ stockState.label }}</span>
        </div>
        <div class="total">
          <span class="total-label">合计</span>
          <strong>¥{{ Number(product.price).toFixed(2) }}</strong>
        </div>
      </div>

      <button type="button" class="buy-btn" :disabled="soldOut" @click="emit('buy', product, 1)">
        {{ soldOut ? '已售罄' : '立即购买' }}
      </button>
    </footer>
  </article>
</template>

<style scoped>
.account-card {
  container-type: inline-size;
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: var(--card-height-desktop);
  background: #FFFFFF;
  border: 1px solid #E5E5EA;
  border-radius: var(--radius-card);
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.04);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.account-card::before {
  content: '';
  position: absolute;
  inset: 0 0 auto 0;
  height: 3px;
  background: #1D1D1F;
  z-index: 1;
}

.account-card:hover {
  border-color: #1D1D1F;
  box-shadow: 0 12px 28px rgba(0, 0, 0, 0.08);
  transform: translateY(-2px);
}

.account-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 18px 16px 12px;
  background: linear-gradient(180deg, rgba(29, 29, 31, 0.03) 0%, rgba(255, 255, 255, 0) 100%);
}

.apple-icon {
  display: block;
  width: 36px;
  height: 36px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.08);
}

.head-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.apple-eyebrow {
  font-size: 11px;
  font-weight: 600;
  letter-spacing: 0.03em;
  color: #6E6E73;
}

.head-meta h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.25;
  color: #1D1D1F;
}

.apple-pill {
  flex-shrink: 0;
  height: 22px;
  padding: 0 9px;
  border-radius: var(--radius-pill);
  background: #F5F5F7;
  color: #1D1D1F;
  font-size: 11px;
  font-weight: 600;
  line-height: 22px;
}

.account-body {
  padding: 0 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.region-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13.5px;
  color: #3A3A3C;
}

.region-row strong {
  color: #1D1D1F;
  font-weight: 700;
}

.flag-wrap {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  overflow: hidden;
  box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.08);
  flex-shrink: 0;
}

.fields {
  display: flex;
  flex-direction: column;
  gap: 9px;
}

.field-row {
  display: grid;
  grid-template-columns: 44px 1fr;
  align-items: center;
  gap: 8px;
  min-height: 42px;
  padding: 10px 12px;
  background: #F5F5F7;
  border-radius: 10px;
}

.field-label {
  font-size: 12.5px;
  font-weight: 600;
  color: #6E6E73;
}

.masked {
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: #8E8E93;
}

.account-footer {
  margin-top: auto;
  padding: 14px 16px 16px;
}

.stat-price-row {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.meta-col {
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-size: 12px;
}

.sales {
  color: #6E6E73;
  font-variant-numeric: tabular-nums;
}

.stock {
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.stock-ok {
  color: #16A34A;
}

.stock-normal {
  color: #4B5563;
}

.stock-low {
  color: #DC2626;
}

.stock-out {
  color: #9CA3AF;
}

.total {
  display: flex;
  align-items: baseline;
  gap: 5px;
}

.total-label {
  font-size: 12px;
  color: #6E6E73;
}

.total strong {
  font-size: 22px;
  font-weight: 800;
  line-height: 1.1;
  color: #1D1D1F;
  font-variant-numeric: tabular-nums;
}

.buy-btn {
  width: 100%;
  height: 40px;
  padding: 0 14px;
  border: none;
  border-radius: 10px;
  background: #0071E3;
  color: #FFFFFF;
  font-size: 14px;
  font-weight: 600;
  transition: background 0.16s ease;
}

.buy-btn:hover:not(:disabled) {
  background: #0077ED;
}

.buy-btn:disabled {
  background: #D1D1D6;
  color: #FFFFFF;
  cursor: not-allowed;
}
</style>
