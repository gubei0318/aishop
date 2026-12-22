<script setup lang="ts">
import { ref, computed } from 'vue'
import type { ProductCardItem } from '@/types'
import { resolveBrandTheme } from '@/utils/brandTheme'
import SafeImage from './SafeImage.vue'

const props = defineProps<{ product: ProductCardItem }>()
const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number): void }>()

const qty = ref(1)
const theme = computed(() => resolveBrandTheme(props.product))
const maxQty = computed(() => Math.max(1, Math.min(props.product.availableStock || 0, props.product.maxPerOrder || 10)))
const soldOut = computed(() => (props.product.availableStock ?? 0) <= 0)
const totalPrice = computed(() => (Number(props.product.price) * qty.value).toFixed(2))
const stockState = computed(() => {
  const stock = props.product.availableStock ?? 0
  if (stock <= 0) return { label: '已售罄', cls: 'stock-out' }
  if (stock >= 20) return { label: '库存充足', cls: 'stock-ok' }
  if (stock <= 10) return { label: `库存 ${stock}`, cls: 'stock-low' }
  return { label: `库存 ${stock}`, cls: 'stock-normal' }
})

function dec() {
  if (qty.value > 1) qty.value--
}
function inc() {
  if (qty.value < maxQty.value) qty.value++
}
function onQtyInput(e: Event) {
  const n = Number((e.target as HTMLInputElement).value)
  if (!Number.isFinite(n) || n < 1) qty.value = 1
  else qty.value = Math.min(maxQty.value, Math.floor(n))
}
function chipClass(color: string) {
  if (color === 'green') return 'chip chip-green'
  if (color === 'orange') return 'chip chip-orange'
  return 'chip chip-blue'
}
</script>

<template>
  <article
    class="product-card standard-card"
    :class="[`brand-${theme.key}`]"
    :style="theme.styleVars"
  >
    <header class="card-head">
      <router-link :to="`/products/${product.id}`" class="icon-wrap">
        <SafeImage :src="product.iconUrl" :alt="product.title" class="card-icon" />
      </router-link>
      <div class="head-meta">
        <span class="brand-eyebrow">{{ theme.brandLabel }}</span>
        <h3>
          <router-link :to="`/products/${product.id}`" :title="product.title">{{ product.title }}</router-link>
        </h3>
      </div>
      <span v-if="product.badgeText" class="official-badge">
        <span class="badge-dot" aria-hidden="true"></span>{{ product.badgeText }}
      </span>
    </header>

    <div class="card-body">
      <div v-if="product.tags?.length" class="tag-row">
        <span v-for="tag in product.tags.slice(0, 3)" :key="tag.label" :class="chipClass(tag.color)">
          {{ tag.label }}
        </span>
      </div>

      <p class="card-subtitle" :title="product.subtitle || ''">{{ product.subtitle || '\u00A0' }}</p>

      <div class="pricing-band">
        <div class="total-price">
          <span class="price-label">合计</span>
          <strong>¥{{ totalPrice }}</strong>
        </div>
        <div class="stepper">
          <button type="button" aria-label="减少数量" :disabled="soldOut || qty <= 1" @click="dec">-</button>
          <input
            type="text"
            inputmode="numeric"
            aria-label="购买数量"
            :value="qty"
            :disabled="soldOut"
            @change="onQtyInput"
          />
          <button type="button" aria-label="增加数量" :disabled="soldOut || qty >= maxQty" @click="inc">+</button>
        </div>
      </div>

      <ul class="highlights">
        <li v-for="hl in product.highlights.slice(0, 4)" :key="hl">
          <span class="check-circle" aria-hidden="true">
            <svg viewBox="0 0 12 12" width="10" height="10" focusable="false">
              <path
                d="M2.5 6.2 4.8 8.5 9.5 3.5"
                fill="none"
                stroke="currentColor"
                stroke-width="1.8"
                stroke-linecap="round"
                stroke-linejoin="round"
              />
            </svg>
          </span>
          <span class="hl-text">{{ hl }}</span>
        </li>
      </ul>
    </div>

    <footer class="card-foot">
      <div class="stat-row">
        <span class="sales">已售 {{ product.salesCount }}</span>
        <span class="stock" :class="stockState.cls">
          <span class="stock-dot" aria-hidden="true"></span>{{ stockState.label }}
        </span>
      </div>

      <button
        type="button"
        class="buy-btn"
        :disabled="soldOut"
        @click="emit('buy', product, qty)"
      >
        {{ soldOut ? '已售罄' : '立即购买' }}
      </button>
    </footer>
  </article>
</template>

<style scoped>
.standard-card {
  container-type: inline-size;
  position: relative;
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: var(--card-height-desktop);
  background: var(--bg-surface);
  border: 1px solid var(--brand-border, #E5E7EB);
  border-radius: var(--radius-card);
  overflow: hidden;
  box-shadow: 0 2px 12px rgba(17, 24, 39, 0.04);
  transition: border-color 0.2s ease, box-shadow 0.2s ease, transform 0.2s ease;
}

.standard-card::before {
  content: '';
  position: absolute;
  inset: 0 0 auto 0;
  height: 3px;
  background: var(--brand-bar);
  z-index: 1;
}

.standard-card:hover {
  border-color: var(--brand-border-hover);
  box-shadow: 0 12px 28px rgba(17, 24, 39, 0.09);
  transform: translateY(-2px);
}

.card-head {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  padding: 17px 16px 10px;
  background: var(--brand-header-wash);
}

.icon-wrap {
  flex-shrink: 0;
  display: block;
  border-radius: 12px;
}

.card-icon {
  display: block;
  width: 44px;
  height: 44px;
  border-radius: 12px;
  object-fit: cover;
  border: 1px solid rgba(17, 24, 39, 0.08);
  box-shadow: 0 2px 6px rgba(17, 24, 39, 0.06);
  background: #FFFFFF;
}

.head-meta {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.brand-eyebrow {
  font-size: 11px;
  font-weight: 700;
  line-height: 1.25;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  color: var(--brand-accent-text);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.head-meta h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 700;
  line-height: 1.3;
  color: #111827;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.head-meta h3 a {
  transition: color 0.15s ease;
}

.head-meta h3 a:hover {
  color: var(--brand-accent);
}

.official-badge {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 22px;
  padding: 0 8px;
  border-radius: var(--radius-pill);
  background: var(--brand-accent-soft);
  color: var(--brand-accent-text);
  font-size: 11px;
  font-weight: 700;
  white-space: nowrap;
}

.badge-dot {
  width: 6px;
  height: 6px;
  border-radius: 9999px;
  background: var(--brand-accent);
}

.card-body {
  display: flex;
  flex-direction: column;
  padding: 0 16px;
}

.tag-row {
  display: flex;
  flex-wrap: nowrap;
  gap: 6px;
  height: 22px;
  margin-bottom: 6px;
  overflow: hidden;
}

.tag-row .chip {
  height: 22px;
  padding: 0 8px;
  border-radius: 6px;
  font-size: 11px;
  font-weight: 600;
  line-height: 22px;
  white-space: nowrap;
}

.card-subtitle {
  margin: 0 0 10px;
  font-size: 12.5px;
  line-height: 19px;
  height: 19px;
  color: #52525B;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pricing-band {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  padding: 8px 10px;
  margin-bottom: 10px;
  background: #F9FAFB;
  border: 1px solid #F1F5F9;
  border-radius: 10px;
}

.total-price {
  display: flex;
  align-items: baseline;
  gap: 5px;
  min-width: 0;
}

.price-label {
  font-size: 12px;
  color: #6B7280;
  white-space: nowrap;
}

.total-price strong {
  font-size: 22px;
  font-weight: 800;
  line-height: 1.1;
  color: #111827;
  font-variant-numeric: tabular-nums;
  white-space: nowrap;
}

.stepper {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  height: 30px;
  background: #FFFFFF;
  border: 1px solid #E5E7EB;
  border-radius: 8px;
  overflow: hidden;
}

.stepper button {
  width: 28px;
  height: 28px;
  border: none;
  background: #FFFFFF;
  color: #374151;
  font-size: 14px;
  font-weight: 600;
  line-height: 1;
  transition: background 0.15s ease, color 0.15s ease;
}

.stepper button:hover:not(:disabled) {
  background: #F3F4F6;
  color: #111827;
}

.stepper button:disabled {
  color: #D1D5DB;
  cursor: not-allowed;
}

.stepper input {
  width: 30px;
  height: 28px;
  border: none;
  border-inline: 1px solid #F1F5F9;
  text-align: center;
  font-size: 13px;
  font-weight: 600;
  color: #111827;
  background: #FFFFFF;
  font-variant-numeric: tabular-nums;
  outline: none;
}

.highlights {
  margin: 0;
  padding: 10px 0 0;
  border-top: 1px solid #F1F5F9;
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.highlights li {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  font-size: 12.5px;
  line-height: 18px;
  color: #374151;
}

.check-circle {
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 16px;
  height: 16px;
  border-radius: 9999px;
  background: var(--brand-accent-soft);
  color: var(--brand-accent);
}

.hl-text {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.card-foot {
  margin-top: auto;
  padding: 12px 16px 16px;
}

.stat-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 8px;
  font-size: 12px;
  line-height: 1.4;
}

.sales {
  color: #6B7280;
  font-variant-numeric: tabular-nums;
}

.stock {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.stock-dot {
  width: 6px;
  height: 6px;
  border-radius: 9999px;
  background: currentColor;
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

.buy-btn {
  width: 100%;
  height: 40px;
  padding: 0 14px;
  border: none;
  border-radius: 10px;
  background: var(--brand-cta-bg);
  color: var(--brand-cta-text);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.01em;
  transition: background 0.16s ease, filter 0.16s ease;
}

.buy-btn:hover:not(:disabled) {
  background: var(--brand-cta-hover);
}

.buy-btn:disabled {
  background: #D1D5DB;
  color: #FFFFFF;
  cursor: not-allowed;
}

@container (max-width: 260px) {
  .pricing-band {
    flex-wrap: wrap;
    justify-content: flex-start;
  }
  .stepper {
    margin-left: auto;
  }
}
</style>
