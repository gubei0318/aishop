<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { ElRow, ElCol, ElCard, ElTable, ElTableColumn, ElTag, ElButton, ElSelect, ElOption, ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { adminApi } from '@/api/admin'
import SafeImage from '@/components/store/SafeImage.vue'

const days = ref<number>(7)
const loading = ref(false)
const categoryFilter = ref<string>('ALL')
const data = ref<any>({
  totalSalesQuantity: 0,
  todaySalesQuantity: 0,
  catalogDisplaySales: 0,
  todayGmv: 0,
  totalGmv: 0,
  totalOrders: 0,
  paidOrdersCount: 0,
  deliveredCount: 0,
  pendingPayCount: 0,
  manualCount: 0,
  pendingTaskCount: 0,
  totalAvailableCards: 0,
  deliveryRate: 100,
  lowStockSkus: [],
  trend: [],
  categoryStats: [],
  topProducts: [],
  orderStatusStats: [],
  productSalesTable: [],
})

const trendChartRef = ref<HTMLElement | null>(null)
const catChartRef = ref<HTMLElement | null>(null)
const topChartRef = ref<HTMLElement | null>(null)

let trendChart: echarts.ECharts | null = null
let catChart: echarts.ECharts | null = null
let topChart: echarts.ECharts | null = null

const categoryOptions = computed<string[]>(() => {
  const names = new Set<string>()
  for (const r of data.value.productSalesTable || []) {
    if (r.categoryName) names.add(r.categoryName)
  }
  return Array.from(names)
})

const filteredProducts = computed(() => {
  const list = data.value.productSalesTable || []
  if (categoryFilter.value === 'ALL') return list
  return list.filter((r: any) => r.categoryName === categoryFilter.value)
})

function renderCharts() {
  // 1. 每日销售数量 + 成交额双轴趋势图
  if (trendChartRef.value) {
    trendChart ??= echarts.init(trendChartRef.value)
    const t = data.value.trend || []
    trendChart.setOption({
      tooltip: { trigger: 'axis' },
      legend: { data: ['销售数量(件)', '成交额(元)'], top: 0 },
      grid: { left: 48, right: 56, top: 38, bottom: 28 },
      xAxis: { type: 'category', data: t.map((x: any) => x.date), axisLine: { lineStyle: { color: '#E5E7EB' } } },
      yAxis: [
        { type: 'value', name: '件', minInterval: 1, splitLine: { lineStyle: { color: '#F3F4F6' } } },
        { type: 'value', name: '元', splitLine: { show: false } },
      ],
      series: [
        {
          name: '销售数量(件)',
          type: 'bar',
          barMaxWidth: 28,
          itemStyle: { color: '#D9001B', borderRadius: [6, 6, 0, 0] },
          data: t.map((x: any) => Number(x.quantity || 0)),
        },
        {
          name: '成交额(元)',
          type: 'line',
          yAxisIndex: 1,
          smooth: true,
          symbolSize: 7,
          lineStyle: { color: '#2563EB', width: 2.5 },
          itemStyle: { color: '#2563EB' },
          data: t.map((x: any) => Number(x.amount || 0)),
        },
      ],
    })
  }

  // 2. 各分类销售数量占比环形图
  if (catChartRef.value) {
    catChart ??= echarts.init(catChartRef.value)
    const cats = (data.value.categoryStats || []).filter((c: any) => Number(c.quantity) > 0)
    const palette = ['#D9001B', '#2563EB', '#16A34A', '#EA580C', '#7C3AED', '#0891B2', '#DB2777', '#65A30D']
    catChart.setOption({
      tooltip: { trigger: 'item', formatter: '{b}: {c} 件 ({d}%)' },
      legend: { bottom: 0, type: 'scroll' },
      color: palette,
      series: [
        {
          type: 'pie',
          radius: ['46%', '72%'],
          center: ['50%', '43%'],
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          data: cats.length
            ? cats.map((c: any) => ({ name: c.categoryName, value: Number(c.quantity) }))
            : [{ name: '暂无成交', value: 0 }],
        },
      ],
    })
  }

  // 3. 热销商品 Top 10 横向条形图
  if (topChartRef.value) {
    topChart ??= echarts.init(topChartRef.value)
    const tops = [...(data.value.topProducts || [])].reverse()
    topChart.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 132, right: 36, top: 14, bottom: 24 },
      xAxis: { type: 'value', minInterval: 1, splitLine: { lineStyle: { color: '#F3F4F6' } } },
      yAxis: {
        type: 'category',
        data: tops.map((p: any) => p.title),
        axisLabel: { width: 120, overflow: 'truncate', color: '#374151', fontSize: 12 },
      },
      series: [
        {
          name: '订单销量(件)',
          type: 'bar',
          barMaxWidth: 18,
          itemStyle: { color: '#E11D48', borderRadius: [0, 6, 6, 0] },
          label: { show: true, position: 'right', color: '#111827', fontSize: 12 },
          data: tops.map((p: any) => Number(p.orderQuantity || 0)),
        },
      ],
    })
  }
}

function handleResize() {
  trendChart?.resize()
  catChart?.resize()
  topChart?.resize()
}

async function load(range = days.value) {
  days.value = range
  loading.value = true
  try {
    const res = await adminApi.dashboard(range)
    if (res.code === 200) {
      data.value = res.data
      await nextTick()
      renderCharts()
    } else {
      ElMessage.error(res.msg)
    }
  } finally {
    loading.value = false
  }
}

function exportCsv() {
  const header = ['商品ID', '商品名称', '分类', '单价(元)', '统计周期销量(件)', '商城展示总销量', '剩余库存', '成交额(元)', '状态']
  const rows = filteredProducts.value.map((r: any) => [
    r.productId,
    `"${String(r.title).replace(/"/g, '""')}"`,
    r.categoryName,
    Number(r.unitPrice).toFixed(2),
    r.orderQuantity,
    r.displaySales,
    r.availableStock,
    Number(r.revenue).toFixed(2),
    r.status === 1 ? '上架' : '下架',
  ])
  const csv = '\uFEFF' + [header.join(','), ...rows.map((r: any) => r.join(','))].join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `aishop-sales-${days.value === 0 ? 'all' : `${days.value}d`}.csv`
  a.click()
  URL.revokeObjectURL(url)
}

function statusTagType(status: string) {
  if (status === 'DELIVERED') return 'success'
  if (status === 'PAID_NEED_MANUAL') return 'danger'
  if (status === 'PENDING_PAY') return 'warning'
  return 'info'
}

onMounted(async () => {
  await load(7)
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  trendChart?.dispose()
  catChart?.dispose()
  topChart?.dispose()
})
</script>

<template>
  <div v-loading="loading" class="dashboard-page">
    <div class="dash-header">
      <div>
        <h1>店铺销售数据可视化看板</h1>
        <p>实时统计各分类与商品的销售数量、成交额、自动发货率及库存预警</p>
      </div>
      <div class="dash-actions">
        <div class="range-pills" role="tablist" aria-label="统计时间范围">
          <button type="button" :class="{ active: days === 7 }" @click="load(7)">近 7 天</button>
          <button type="button" :class="{ active: days === 30 }" @click="load(30)">近 30 天</button>
          <button type="button" :class="{ active: days === 0 }" @click="load(0)">全部</button>
        </div>
        <ElButton round @click="load(days)">刷新</ElButton>
        <ElButton type="primary" round @click="exportCsv">导出销量 CSV</ElButton>
      </div>
    </div>

    <ElRow :gutter="16" class="kpi-row">
      <ElCol :xs="12" :md="6">
        <div class="kpi-card primary-tint">
          <div class="kpi-top">
            <span class="kpi-label">总销售数量</span>
            <span class="kpi-pill red">今日 +{{ data.todaySalesQuantity }}</span>
          </div>
          <div class="kpi-val crimson">{{ data.totalSalesQuantity }} <small>件</small></div>
          <div class="kpi-foot">商城展示累计：{{ data.catalogDisplaySales }} 件</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-top">
            <span class="kpi-label">今日成交额</span>
            <span class="kpi-pill blue">{{ data.todaySalesQuantity }} 件已售</span>
          </div>
          <div class="kpi-val">¥{{ Number(data.todayGmv).toFixed(2) }}</div>
          <div class="kpi-foot">统计周期总额：¥{{ Number(data.totalGmv).toFixed(2) }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-top">
            <span class="kpi-label">自动发货率</span>
            <span class="kpi-pill green">已发 {{ data.deliveredCount }}</span>
          </div>
          <div class="kpi-val">{{ Number(data.deliveryRate).toFixed(1) }}<small>%</small></div>
          <div class="kpi-foot">待人工补发：{{ data.manualCount }} 单 · 待审任务：{{ data.pendingTaskCount }}</div>
        </div>
      </ElCol>
      <ElCol :xs="12" :md="6">
        <div class="kpi-card">
          <div class="kpi-top">
            <span class="kpi-label">可用卡密库存</span>
            <span class="kpi-pill orange">预警 {{ data.lowStockSkus.length }}</span>
          </div>
          <div class="kpi-val">{{ data.totalAvailableCards }} <small>张</small></div>
          <div class="kpi-foot">全站订单数：{{ data.totalOrders }} 笔</div>
        </div>
      </ElCol>
    </ElRow>

    <ElRow :gutter="16" class="section-row">
      <ElCol :xs="24" :lg="15">
        <ElCard header="每日销售数量与成交额趋势">
          <div ref="trendChartRef" class="chart-box" />
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :lg="9">
        <ElCard header="各分类销售数量占比">
          <div ref="catChartRef" class="chart-box" />
        </ElCard>
      </ElCol>
    </ElRow>

    <ElRow :gutter="16" class="section-row">
      <ElCol :xs="24" :lg="14">
        <ElCard header="热销商品销售数量 Top 10">
          <div ref="topChartRef" class="chart-box tall" />
        </ElCard>
      </ElCol>
      <ElCol :xs="24" :lg="10">
        <ElCard header="订单状态分布" class="mb-card">
          <div class="status-grid">
            <div v-for="s in data.orderStatusStats" :key="s.status" class="status-tile">
              <ElTag :type="statusTagType(s.status)" effect="light">{{ s.label }}</ElTag>
              <strong>{{ s.count }}</strong>
            </div>
          </div>
        </ElCard>
        <ElCard header="低库存 SKU 预警（< 5）">
          <div v-if="!data.lowStockSkus.length" class="empty-ok">✓ 所有在售规格库存充足</div>
          <ElTable v-else :data="data.lowStockSkus" size="small">
            <ElTableColumn prop="productTitle" label="商品" />
            <ElTableColumn prop="skuName" label="规格" width="110" />
            <ElTableColumn label="库存" width="76">
              <template #default="{ row }"><ElTag type="danger">{{ row.stock }}</ElTag></template>
            </ElTableColumn>
          </ElTable>
        </ElCard>
      </ElCol>
    </ElRow>

    <ElCard>
      <template #header>
        <div class="table-head">
          <span>商品销售数量明细表（{{ filteredProducts.length }} 款）</span>
          <ElSelect v-model="categoryFilter" size="small" style="width: 160px">
            <ElOption label="全部分类" value="ALL" />
            <ElOption v-for="name in categoryOptions" :key="name" :label="name" :value="name" />
          </ElSelect>
        </div>
      </template>

      <ElTable :data="filteredProducts" size="small" border>
        <ElTableColumn label="商品" min-width="210">
          <template #default="{ row }">
            <div class="prod-cell">
              <SafeImage :src="row.iconUrl" :alt="row.title" class="mini-icon" />
              <span>{{ row.title }}</span>
            </div>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="categoryName" label="分类" width="120" />
        <ElTableColumn label="单价" width="100" align="right">
          <template #default="{ row }">¥{{ Number(row.unitPrice).toFixed(2) }}</template>
        </ElTableColumn>
        <ElTableColumn prop="orderQuantity" label="周期销量(件)" width="120" align="right" sortable>
          <template #default="{ row }">
            <strong class="qty-num">{{ row.orderQuantity }}</strong>
          </template>
        </ElTableColumn>
        <ElTableColumn prop="displaySales" label="累计展示销量" width="120" align="right" sortable />
        <ElTableColumn label="剩余库存" width="100" align="center" sortable prop="availableStock">
          <template #default="{ row }">
            <ElTag :type="row.availableStock >= 20 ? 'success' : row.availableStock >= 5 ? 'warning' : 'danger'" effect="light">
              {{ row.availableStock }}
            </ElTag>
          </template>
        </ElTableColumn>
        <ElTableColumn label="成交额" width="120" align="right" sortable prop="revenue">
          <template #default="{ row }">¥{{ Number(row.revenue).toFixed(2) }}</template>
        </ElTableColumn>
        <ElTableColumn label="状态" width="84" align="center">
          <template #default="{ row }">
            <ElTag :type="row.status === 1 ? 'success' : 'info'" size="small">{{ row.status === 1 ? '上架' : '下架' }}</ElTag>
          </template>
        </ElTableColumn>
      </ElTable>
    </ElCard>
  </div>
</template>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.dash-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}
.dash-header h1 {
  margin: 0 0 4px;
  font-size: 22px;
  font-weight: 800;
  color: #111827;
}
.dash-header p {
  margin: 0;
  font-size: 13px;
  color: #6B7280;
}
.dash-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.range-pills {
  display: inline-flex;
  background: #FFFFFF;
  border: 1px solid #E5E7EB;
  border-radius: 9999px;
  padding: 3px;
}
.range-pills button {
  border: none;
  background: transparent;
  padding: 6px 14px;
  border-radius: 9999px;
  font-size: 13px;
  color: #4B5563;
  font-weight: 500;
}
.range-pills button.active {
  background: #D9001B;
  color: #FFFFFF;
  font-weight: 600;
}
.kpi-card {
  background: #FFFFFF;
  border: 1px solid #E5E7EB;
  border-radius: 14px;
  padding: 18px 20px;
  box-shadow: 0 2px 10px rgba(17, 24, 39, 0.04);
  margin-bottom: 12px;
}
.kpi-card.primary-tint {
  background: linear-gradient(135deg, #FFFFFF 0%, #FFF1F2 100%);
  border-color: #FECDD3;
}
.kpi-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}
.kpi-label {
  font-size: 13px;
  font-weight: 600;
  color: #6B7280;
}
.kpi-pill {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 9999px;
}
.kpi-pill.red { background: #FFE4E6; color: #D9001B; }
.kpi-pill.blue { background: #EFF6FF; color: #2563EB; }
.kpi-pill.green { background: #ECFDF5; color: #16A34A; }
.kpi-pill.orange { background: #FFF7ED; color: #EA580C; }
.kpi-val {
  font-size: 28px;
  font-weight: 800;
  color: #111827;
  font-variant-numeric: tabular-nums;
  line-height: 1.2;
}
.kpi-val.crimson {
  color: #D9001B;
}
.kpi-val small {
  font-size: 14px;
  font-weight: 600;
}
.kpi-foot {
  margin-top: 8px;
  font-size: 12px;
  color: #9CA3AF;
}
.chart-box {
  height: 300px;
  width: 100%;
}
.chart-box.tall {
  height: 360px;
}
.mb-card {
  margin-bottom: 16px;
}
.status-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}
.status-tile {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 12px;
  background: #F9FAFB;
  border-radius: 10px;
}
.status-tile strong {
  font-size: 18px;
  color: #111827;
}
.empty-ok {
  text-align: center;
  color: #16A34A;
  font-weight: 600;
  padding: 20px 0;
  font-size: 13px;
}
.table-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.prod-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}
.mini-icon {
  width: 26px;
  height: 26px;
  border-radius: 6px;
  flex-shrink: 0;
}
.qty-num {
  color: #D9001B;
  font-variant-numeric: tabular-nums;
}
</style>
