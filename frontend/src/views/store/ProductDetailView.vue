<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { storeApi } from '@/api/store'
import { safeSetHTML } from '@/utils/safeHtml'
import type { ProductCardItem, ProductDetail, SkuVO } from '@/types'
import SafeImage from '@/components/store/SafeImage.vue'

const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number, sku?: SkuVO): void }>()

const route = useRoute()
const detail = ref<ProductDetail | null>(null)
const errorMsg = ref('')
const loading = ref(false)
const selectedSku = ref<SkuVO | null>(null)
const qty = ref(1)
const activeTab = ref<'intro' | 'notice' | 'tutorial'>('intro')
const introRef = ref<HTMLElement | null>(null)
const noticeRef = ref<HTMLElement | null>(null)

const maxQty = computed(() => Math.max(1, Math.min(selectedSku.value?.availableStock || 0, selectedSku.value?.maxPerOrder || 10)))
const soldOut = computed(() => !selectedSku.value || selectedSku.value.availableStock <= 0)

function selectSku(sku: SkuVO) {
  selectedSku.value = sku
  if (qty.value > Math.max(1, Math.min(sku.availableStock, sku.maxPerOrder))) {
    qty.value = Math.max(1, Math.min(sku.availableStock, sku.maxPerOrder))
  }
}

async function renderSanitized() {
  if (!detail.value) return
  if (activeTab.value === 'intro') await safeSetHTML(introRef.value, detail.value.description || '<p>暂无介绍</p>')
  if (activeTab.value === 'notice') await safeSetHTML(noticeRef.value, detail.value.notice || '<p>暂无须知</p>')
}

watch(activeTab, () => void renderSanitized())

async function load() {
  const id = Number(route.params.id)
  if (!Number.isFinite(id) || id <= 0) {
    errorMsg.value = '商品不存在或参数非法'
    return
  }
  loading.value = true
  errorMsg.value = ''
  try {
    const res = await storeApi.productDetail(id)
    if (res.code !== 200) {
      errorMsg.value = res.msg || '商品已下架或不存在'
      detail.value = null
      return
    }
    detail.value = res.data
    const firstAvailable = res.data.skus.find((s) => s.availableStock > 0)
    selectedSku.value = firstAvailable || res.data.skus[0] || null
    qty.value = 1
    setTimeout(() => void renderSanitized(), 0)
  } catch (e: any) {
    errorMsg.value = e.message || '加载失败'
  } finally {
    loading.value = false
  }
}

function triggerBuy() {
  if (!detail.value || !selectedSku.value || soldOut.value) return
  const card: ProductCardItem = {
    id: detail.value.id,
    categoryId: 0,
    categoryCode: detail.value.categoryCode,
    categoryName: detail.value.categoryName,
    cardVariant: detail.value.cardVariant,
    title: detail.value.title,
    subtitle: detail.value.subtitle,
    iconUrl: detail.value.iconUrl,
    region: detail.value.region,
    tags: detail.value.tags,
    highlights: detail.value.highlights,
    salesCount: detail.value.salesCount,
    defaultSkuId: selectedSku.value.id,
    price: selectedSku.value.price,
    availableStock: selectedSku.value.availableStock,
    maxPerOrder: selectedSku.value.maxPerOrder,
  }
  emit('buy', card, qty.value, selectedSku.value)
}

onMounted(load)
watch(() => route.params.id, load)
</script>

<template>
  <section class="container detail-page">
    <div v-if="loading" class="state-box">正在加载商品详情…</div>
    <div v-else-if="errorMsg" class="state-box">
      <h2>{{ errorMsg }}</h2>
      <div class="err-actions">
        <router-link to="/" class="btn-primary">返回首页</router-link>
        <router-link to="/ai-tools" class="btn-ghost">逛逛 AI 工具账号</router-link>
      </div>
    </div>

    <template v-else-if="detail">
      <nav class="breadcrumb" aria-label="面包屑">
        <router-link to="/">首页</router-link> /
        <router-link :to="detail.groupType === 'NETWORK' ? '/network' : '/ai-tools'">
          {{ detail.groupType === 'NETWORK' ? '上网流量' : 'AI工具账号' }}
        </router-link> /
        <span>{{ detail.categoryName }}</span> /
        <strong>{{ detail.title }}</strong>
      </nav>

      <div class="top-card">
        <div class="img-col">
          <SafeImage :src="detail.iconUrl" :alt="detail.title" class="detail-img" />
        </div>
        <div class="info-col">
          <h1>{{ detail.title }}</h1>
          <div class="outline-tags">
            <span v-for="t in detail.tags" :key="t.label" class="outline-tag">{{ t.label }}</span>
          </div>

          <div class="price-box">
            <span class="price">¥{{ selectedSku ? Number(selectedSku.price).toFixed(2) : '0.00' }}</span>
            <span class="meta">已售 {{ detail.salesCount }}</span>
            <span v-if="soldOut" class="meta out">已售罄</span>
            <span v-else class="meta ok">库存 {{ selectedSku?.availableStock }}</span>
          </div>

          <div class="spec-row">
            <span class="label">选择规格</span>
            <div class="sku-list">
              <button
                v-for="sku in detail.skus"
                :key="sku.id"
                type="button"
                :class="['sku-btn', { active: selectedSku?.id === sku.id, empty: sku.availableStock <= 0 }]"
                @click="selectSku(sku)"
              >
                {{ sku.skuName }} · ¥{{ Number(sku.price).toFixed(2) }}
                <small v-if="sku.availableStock <= 0">（售罄）</small>
              </button>
            </div>
          </div>

          <div class="spec-row">
            <span class="label">数量</span>
            <div class="stepper">
              <button type="button" :disabled="soldOut || qty <= 1" @click="qty--">-</button>
              <span>{{ qty }}</span>
              <button type="button" :disabled="soldOut || qty >= maxQty" @click="qty++">+</button>
            </div>
          </div>

          <button type="button" class="btn-primary cta-buy" :disabled="soldOut" @click="triggerBuy">
            {{ soldOut ? '已售罄' : '立即购买' }}
          </button>

          <div class="trust-strip">自动发货 · 数据隔离 · 售后保障</div>
        </div>
      </div>

      <div class="detail-tabs-card">
        <div class="tabs-head" role="tablist">
          <button type="button" role="tab" :aria-selected="activeTab === 'intro'" :class="{ active: activeTab === 'intro' }" @click="activeTab = 'intro'">商品介绍</button>
          <button type="button" role="tab" :aria-selected="activeTab === 'notice'" :class="{ active: activeTab === 'notice' }" @click="activeTab = 'notice'">购买须知</button>
          <button type="button" role="tab" :aria-selected="activeTab === 'tutorial'" :class="{ active: activeTab === 'tutorial' }" @click="activeTab = 'tutorial'">使用教程</button>
        </div>

        <div v-show="activeTab === 'intro'" ref="introRef" class="tab-panel rich-text" />
        <div v-show="activeTab === 'notice'" ref="noticeRef" class="tab-panel rich-text" />
        <div v-show="activeTab === 'tutorial'" class="tab-panel tutorial-grid">
          <div v-for="step in detail.tutorial" :key="step.step" class="step-card">
            <span class="step-num">{{ step.step }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.desc }}</p>
          </div>
        </div>
      </div>
    </template>
  </section>
</template>

<style scoped>
.detail-page { padding-top: 20px; }
.breadcrumb { font-size: 13px; color: var(--text-muted); margin-bottom: 16px; }
.breadcrumb a:hover { color: var(--color-primary); }
.breadcrumb strong { color: var(--text-primary); }
.top-card {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 32px;
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: 16px;
  padding: 28px;
  margin-bottom: 20px;
}
.detail-img {
  width: 100%;
  aspect-ratio: 1 / 1;
  border-radius: 14px;
  object-fit: cover;
  border: 1px solid #F3F4F6;
}
.info-col h1 { margin: 0 0 10px; font-size: 24px; }
.outline-tags { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.outline-tag { padding: 3px 10px; border: 1px solid #86EFAC; color: var(--color-success); background: var(--color-success-soft); border-radius: 6px; font-size: 12px; }
.price-box { display: flex; align-items: baseline; gap: 16px; background: #FFF5F6; padding: 14px 18px; border-radius: 10px; margin-bottom: 18px; }
.price { font-size: 28px; font-weight: 800; color: var(--color-primary); }
.meta { font-size: 13px; color: var(--text-secondary); }
.meta.ok { color: var(--color-success); font-weight: 600; }
.meta.out { color: var(--text-muted); }
.spec-row { display: flex; align-items: center; gap: 14px; margin-bottom: 16px; }
.label { width: 68px; font-size: 13px; color: var(--text-secondary); flex-shrink: 0; }
.sku-list { display: flex; flex-wrap: wrap; gap: 8px; }
.sku-btn { padding: 8px 14px; border: 1px solid var(--border-subtle); border-radius: 8px; background: #fff; font-size: 13px; }
.sku-btn.active { border-color: var(--color-primary); color: var(--color-primary); background: var(--color-primary-soft); font-weight: 600; }
.sku-btn.empty { opacity: 0.6; }
.stepper { display: inline-flex; align-items: center; border: 1px solid var(--border-subtle); border-radius: 8px; }
.stepper button { width: 32px; height: 32px; border: none; background: #F9FAFB; font-weight: 700; }
.stepper span { width: 40px; text-align: center; font-size: 14px; }
.cta-buy { padding: 12px 44px; font-size: 16px; }
.trust-strip { margin-top: 14px; font-size: 12px; color: var(--text-muted); }
.detail-tabs-card { background: #fff; border: 1px solid var(--border-subtle); border-radius: 16px; overflow: hidden; }
.tabs-head { display: flex; border-bottom: 1px solid var(--border-subtle); background: #FAFAFC; }
.tabs-head button { padding: 14px 24px; border: none; background: transparent; font-size: 14px; font-weight: 600; color: var(--text-secondary); border-bottom: 2px solid transparent; }
.tabs-head button.active { color: var(--color-primary); border-bottom-color: var(--color-primary); background: #fff; }
.tab-panel { padding: 24px; font-size: 14px; line-height: 1.8; color: var(--text-secondary); }
.tutorial-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; }
.step-card { border: 1px solid var(--border-subtle); border-radius: 12px; padding: 18px; background: #FAFAFC; }
.step-num { display: inline-block; font-size: 20px; font-weight: 800; color: var(--color-primary); margin-bottom: 6px; }
.step-card h3 { margin: 0 0 6px; font-size: 15px; color: var(--text-primary); }
.step-card p { margin: 0; font-size: 13px; }
.state-box { background: #fff; border-radius: 16px; padding: 56px 20px; text-align: center; }
.err-actions { margin-top: 16px; display: flex; justify-content: center; gap: 12px; }
@media (max-width: 768px) {
  .top-card { grid-template-columns: 1fr; }
  .tutorial-grid { grid-template-columns: 1fr; }
}
</style>
