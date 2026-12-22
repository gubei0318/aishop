<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { storeApi } from '@/api/store'
import type { CategoryItem, ProductCardItem, TickerItem } from '@/types'
import HeroBanner from '@/components/store/HeroBanner.vue'
import ProductCardStandard from '@/components/store/ProductCardStandard.vue'
import ProductCardAccount from '@/components/store/ProductCardAccount.vue'

const emit = defineEmits<{ (e: 'buy', product: ProductCardItem, qty: number): void }>()

const route = useRoute()
const router = useRouter()

const categories = ref<CategoryItem[]>([])
const ticker = ref<TickerItem[]>([])
const products = ref<ProductCardItem[]>([])
const total = ref(0)
const pageSize = 9
const loading = ref(false)

const activeCategory = ref<string>(String(route.query.category || 'all'))
const currentPage = ref<number>(Math.max(1, Number(route.query.page || 1)))

const aiCategories = () => categories.value.filter((c) => c.groupType === 'AI_TOOL')
const otherCategories = () => categories.value.filter((c) => c.groupType !== 'AI_TOOL')
const totalPages = () => Math.max(1, Math.ceil(total.value / pageSize))

async function loadMeta() {
  const [catRes, tickRes] = await Promise.all([storeApi.categories(), storeApi.ticker()])
  if (catRes.code === 200) categories.value = catRes.data
  if (tickRes.code === 200) ticker.value = tickRes.data
}

async function loadProducts() {
  loading.value = true
  try {
    const res = await storeApi.products({
      categoryCode: activeCategory.value === 'all' ? undefined : activeCategory.value,
      pageNum: currentPage.value,
      pageSize,
    })
    if (res.code === 200) {
      products.value = res.data.records
      total.value = res.data.total
      currentPage.value = res.data.pageNum
    }
  } finally {
    loading.value = false
  }
}

function selectCategory(code: string) {
  activeCategory.value = code
  currentPage.value = 1
  router.replace({ query: { ...(code !== 'all' ? { category: code } : {}), page: '1' }, hash: '#product-list' })
  void loadProducts()
}

function goPage(p: number) {
  const target = Math.min(Math.max(p, 1), totalPages())
  currentPage.value = target
  router.replace({
    query: { ...(activeCategory.value !== 'all' ? { category: activeCategory.value } : {}), page: String(target) },
    hash: '#product-list',
  })
  void loadProducts()
  document.getElementById('product-list')?.scrollIntoView({ behavior: 'smooth' })
}

watch(() => route.query.page, (p) => {
  const n = Math.max(1, Number(p || 1))
  if (n !== currentPage.value) {
    currentPage.value = n
    void loadProducts()
  }
})

onMounted(async () => {
  await loadMeta()
  await loadProducts()
})
</script>

<template>
  <div>
    <HeroBanner :ticker="ticker" />

    <section id="product-list" class="container catalog-layout">
      <aside class="sidebar" aria-label="商品分类侧栏">
        <div class="side-group">
          <h3>AI工具账号</h3>
          <button
            v-for="cat in aiCategories()"
            :key="cat.code"
            type="button"
            :class="['side-btn', { active: activeCategory === cat.code }]"
            @click="selectCategory(cat.code)"
          >
            {{ cat.name }}
          </button>
        </div>
        <div class="side-group">
          <h3>上网流量与账号</h3>
          <button
            v-for="cat in otherCategories()"
            :key="cat.code"
            type="button"
            :class="['side-btn', { active: activeCategory === cat.code }]"
            @click="selectCategory(cat.code)"
          >
            {{ cat.name }}
          </button>
        </div>
      </aside>

      <div class="catalog-main">
        <div class="tabs-bar" role="tablist" aria-label="商品分类标签">
          <button
            type="button"
            role="tab"
            :aria-selected="activeCategory === 'all'"
            :class="['tab-pill', { active: activeCategory === 'all' }]"
            @click="selectCategory('all')"
          >
            全部
          </button>
          <button
            v-for="cat in categories"
            :key="cat.code"
            type="button"
            role="tab"
            :aria-selected="activeCategory === cat.code"
            :class="['tab-pill', { active: activeCategory === cat.code }]"
            @click="selectCategory(cat.code)"
          >
            {{ cat.name }}
          </button>
        </div>

        <div v-if="loading" class="state-box">正在加载精选商品…</div>
        <div v-else-if="products.length === 0" class="state-box">当前分类暂无上架商品</div>
        <div v-else class="product-grid">
          <template v-for="p in products" :key="p.id">
            <ProductCardAccount v-if="p.cardVariant === 'ACCOUNT_MASKED'" :product="p" @buy="(item, q) => emit('buy', item, q)" />
            <ProductCardStandard v-else :product="p" @buy="(item, q) => emit('buy', item, q)" />
          </template>
        </div>

        <nav v-if="totalPages() > 1" class="pagination" aria-label="商品分页">
          <button type="button" :disabled="currentPage <= 1" @click="goPage(currentPage - 1)">&lt;</button>
          <button
            v-for="p in totalPages()"
            :key="p"
            type="button"
            :class="{ active: currentPage === p }"
            @click="goPage(p)"
          >
            {{ p }}
          </button>
          <button type="button" :disabled="currentPage >= totalPages()" @click="goPage(currentPage + 1)">&gt;</button>
        </nav>
      </div>
    </section>
  </div>
</template>

<style scoped>
.catalog-layout {
  display: grid;
  grid-template-columns: 200px 1fr;
  gap: 20px;
  margin-top: 24px;
  scroll-margin-top: 84px;
}
.sidebar {
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-card);
  padding: 14px;
  height: fit-content;
  position: sticky;
  top: 78px;
}
.side-group {
  margin-bottom: 16px;
}
.side-group:last-child {
  margin-bottom: 0;
}
.side-group h3 {
  margin: 0 0 8px;
  font-size: 13px;
  font-weight: 700;
  color: var(--text-muted);
  padding-left: 8px;
}
.side-btn {
  display: block;
  width: 100%;
  text-align: left;
  padding: 8px 10px;
  border: none;
  background: transparent;
  border-radius: 8px;
  font-size: 13px;
  color: var(--text-secondary);
}
.side-btn:hover {
  background: #F9FAFB;
  color: var(--text-primary);
}
.side-btn.active {
  background: var(--color-primary-soft);
  color: var(--color-primary);
  font-weight: 700;
}
.tabs-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}
.tab-pill {
  padding: 6px 14px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--border-subtle);
  background: #fff;
  font-size: 13px;
  color: var(--text-secondary);
}
.tab-pill.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
  font-weight: 600;
}
.product-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: var(--grid-gap);
  align-items: stretch;
}
.state-box {
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: var(--radius-card);
  padding: 48px 20px;
  text-align: center;
  color: var(--text-muted);
}
.pagination {
  margin-top: 24px;
  display: flex;
  justify-content: center;
  gap: 8px;
}
.pagination button {
  min-width: 36px;
  height: 36px;
  border-radius: 8px;
  border: 1px solid var(--border-subtle);
  background: #fff;
  font-size: 14px;
}
.pagination button.active {
  background: var(--color-primary);
  border-color: var(--color-primary);
  color: #fff;
  font-weight: 700;
}
.pagination button:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}
@media (max-width: 1199px) {
  .catalog-layout {
    grid-template-columns: 1fr;
  }
  .sidebar {
    display: none;
  }
  .product-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
@media (max-width: 639px) {
  .product-grid {
    grid-template-columns: 1fr;
  }
}
</style>
