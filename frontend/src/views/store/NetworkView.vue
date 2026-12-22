<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { storeApi } from '@/api/store'
import type { ProductCardItem } from '@/types'
import ProductCardStandard from '@/components/store/ProductCardStandard.vue'

const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number): void }>()

const activeCycle = ref<'all' | 'MONTHLY' | 'ONCE'>('all')
const products = ref<ProductCardItem[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await storeApi.products({
      groupType: 'NETWORK',
      billingCycle: activeCycle.value === 'all' ? undefined : activeCycle.value,
      pageNum: 1,
      pageSize: 18,
    })
    if (res.code === 200) products.value = res.data.records
  } finally {
    loading.value = false
  }
}

function selectCycle(c: 'all' | 'MONTHLY' | 'ONCE') {
  activeCycle.value = c
  void load()
}

onMounted(load)
</script>

<template>
  <section class="container subpage">
    <div class="page-head">
      <h1>上网流量</h1>
      <p>高速多地区专线节点，支持月付灵活续订与一次性不限时流量包</p>
    </div>
    <div class="tabs-bar" role="tablist">
      <button type="button" role="tab" :aria-selected="activeCycle === 'all'" :class="['tab-pill', { active: activeCycle === 'all' }]" @click="selectCycle('all')">全部</button>
      <button type="button" role="tab" :aria-selected="activeCycle === 'MONTHLY'" :class="['tab-pill', { active: activeCycle === 'MONTHLY' }]" @click="selectCycle('MONTHLY')">月付</button>
      <button type="button" role="tab" :aria-selected="activeCycle === 'ONCE'" :class="['tab-pill', { active: activeCycle === 'ONCE' }]" @click="selectCycle('ONCE')">一次性</button>
    </div>
    <div v-if="loading" class="state-box">加载中…</div>
    <div v-else-if="!products.length" class="state-box">暂无对应计费方式套餐</div>
    <div v-else class="grid-3">
      <ProductCardStandard v-for="p in products" :key="p.id" :product="p" @buy="(item, q) => emit('buy', item, q)" />
    </div>
  </section>
</template>

<style scoped>
.subpage { padding-top: 24px; }
.page-head { margin-bottom: 18px; }
.page-head h1 { margin: 0 0 6px; font-size: 24px; }
.page-head p { margin: 0; font-size: 14px; color: var(--text-secondary); }
.tabs-bar { display: flex; gap: 8px; margin-bottom: 18px; }
.tab-pill { padding: 6px 16px; border-radius: var(--radius-pill); border: 1px solid var(--border-subtle); background: #fff; font-size: 13px; }
.tab-pill.active { background: var(--color-primary); border-color: var(--color-primary); color: #fff; font-weight: 600; }
.grid-3 { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--grid-gap); align-items: stretch; }
.state-box { background: #fff; padding: 48px; text-align: center; border-radius: var(--radius-card); color: var(--text-muted); }
@media (max-width: 1199px) { .grid-3 { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 639px) { .grid-3 { grid-template-columns: 1fr; } }
</style>
