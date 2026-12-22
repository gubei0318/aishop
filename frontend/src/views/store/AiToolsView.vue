<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { storeApi } from '@/api/store'
import type { CategoryItem, ProductCardItem } from '@/types'
import ProductCardStandard from '@/components/store/ProductCardStandard.vue'

const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number): void }>()

const categories = ref<CategoryItem[]>([])
const products = ref<ProductCardItem[]>([])
const activeCode = ref('all')
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await storeApi.products({
      groupType: 'AI_TOOL',
      categoryCode: activeCode.value === 'all' ? undefined : activeCode.value,
      pageNum: 1,
      pageSize: 18,
    })
    if (res.code === 200) products.value = res.data.records
  } finally {
    loading.value = false
  }
}

function selectTab(code: string) {
  activeCode.value = code
  void load()
}

onMounted(async () => {
  const c = await storeApi.categories('AI_TOOL')
  if (c.code === 200) categories.value = c.data
  await load()
})
</script>

<template>
  <section class="container subpage">
    <div class="page-head">
      <h1>AI 工具账号</h1>
      <p>精选官方直充 AI 工具账号，自动发货、售后保障</p>
    </div>
    <div class="tabs-bar" role="tablist">
      <button type="button" role="tab" :aria-selected="activeCode === 'all'" :class="['tab-pill', { active: activeCode === 'all' }]" @click="selectTab('all')">全部</button>
      <button v-for="c in categories" :key="c.code" type="button" role="tab" :aria-selected="activeCode === c.code" :class="['tab-pill', { active: activeCode === c.code }]" @click="selectTab(c.code)">
        {{ c.name }}
      </button>
    </div>
    <div v-if="loading" class="state-box">加载中…</div>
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
.tabs-bar { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 18px; }
.tab-pill { padding: 6px 14px; border-radius: var(--radius-pill); border: 1px solid var(--border-subtle); background: #fff; font-size: 13px; }
.tab-pill.active { background: var(--color-primary); border-color: var(--color-primary); color: #fff; font-weight: 600; }
.grid-3 { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: var(--grid-gap); align-items: stretch; }
.state-box { background: #fff; padding: 48px; text-align: center; border-radius: var(--radius-card); color: var(--text-muted); }
@media (max-width: 1199px) { .grid-3 { grid-template-columns: repeat(2, minmax(0, 1fr)); } }
@media (max-width: 639px) { .grid-3 { grid-template-columns: 1fr; } }
</style>
