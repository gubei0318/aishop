<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTabs, ElTabPane, ElForm, ElFormItem, ElInput, ElButton, ElTable, ElTableColumn, ElMessage } from 'element-plus'
import { adminApi } from '@/api/admin'

const configs = ref<any[]>([])
const tickers = ref<any[]>([])
const newTicker = ref({ maskedBuyer: '18****66', actionText: '拍下了', productName: 'ChatGPT Plus 账号', detailTag: '自动发货', status: 1 })

async function load() {
  const [c, t] = await Promise.all([adminApi.siteConfig(), adminApi.ticker()])
  if (c.code === 200) configs.value = c.data
  if (t.code === 200) tickers.value = t.data
}

async function saveConfigs() {
  const res = await adminApi.saveSiteConfig(configs.value)
  if (res.code === 200) ElMessage.success('配置已保存并刷新前台缓存')
  else ElMessage.error(res.msg)
}

async function addTicker() {
  const res = await adminApi.addTicker(newTicker.value)
  if (res.code === 200) { ElMessage.success('已添加'); await load() }
}

async function delTicker(id: number) {
  await adminApi.delTicker(id)
  await load()
}

onMounted(load)
</script>

<template>
  <ElCard>
    <ElTabs>
      <ElTabPane label="站点动态配置">
        <ElForm label-width="200px" style="max-width: 720px">
          <ElFormItem v-for="c in configs" :key="c.configKey" :label="c.remark || c.configKey">
            <ElInput v-model="c.configValue" />
          </ElFormItem>
          <ElFormItem>
            <ElButton type="danger" @click="saveConfigs">保存并刷新前台缓存</ElButton>
          </ElFormItem>
        </ElForm>
      </ElTabPane>
      <ElTabPane label="实时成交播报">
        <div style="display: flex; gap: 8px; margin-bottom: 12px">
          <ElInput v-model="newTicker.maskedBuyer" placeholder="脱敏买家" style="width: 140px" />
          <ElInput v-model="newTicker.productName" placeholder="商品名" style="width: 220px" />
          <ElInput v-model="newTicker.detailTag" placeholder="标签" style="width: 140px" />
          <ElButton type="danger" @click="addTicker">新增播报</ElButton>
        </div>
        <ElTable :data="tickers" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="maskedBuyer" label="脱敏买家" width="140" />
          <ElTableColumn prop="productName" label="商品" />
          <ElTableColumn prop="detailTag" label="标签" width="120" />
          <ElTableColumn prop="sourceType" label="来源" width="100" />
          <ElTableColumn label="操作" width="80">
            <template #default="{ row }"><ElButton link type="danger" @click="delTicker(row.id)">删除</ElButton></template>
          </ElTableColumn>
        </ElTable>
      </ElTabPane>
    </ElTabs>
  </ElCard>
</template>
