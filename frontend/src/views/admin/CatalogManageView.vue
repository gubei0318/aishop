<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTabs, ElTabPane, ElTable, ElTableColumn, ElButton, ElTag, ElDialog, ElForm, ElFormItem, ElInput, ElInputNumber, ElSelect, ElOption, ElMessage } from 'element-plus'
import { adminApi } from '@/api/admin'
import SafeImage from '@/components/store/SafeImage.vue'

const categories = ref<any[]>([])
const products = ref<any[]>([])
const prodDialog = ref(false)
const editProd = ref<any>({})

async function loadAll() {
  const [c, p] = await Promise.all([adminApi.categories(), adminApi.products()])
  if (c.code === 200) categories.value = c.data
  if (p.code === 200) products.value = p.data
}

function openCreate() {
  editProd.value = { title: '', subtitle: '', categoryId: categories.value[0]?.id, cardVariant: 'STANDARD', status: 1, sortOrder: 20, iconUrl: '/api/v1/public/assets/icons/chatgpt.svg', tagsJson: '[]', highlightsJson: '["官方正品","自动发货"]' }
  prodDialog.value = true
}

function openEdit(row: any) {
  editProd.value = { ...row }
  prodDialog.value = true
}

async function saveProduct() {
  const res = await adminApi.saveProduct(editProd.value)
  if (res.code === 200) {
    ElMessage.success('保存成功')
    prodDialog.value = false
    await loadAll()
  } else {
    ElMessage.error(res.msg)
  }
}

onMounted(loadAll)
</script>

<template>
  <ElCard>
    <ElTabs>
      <ElTabPane label="商品与 SKU">
        <div style="margin-bottom: 12px">
          <ElButton type="danger" @click="openCreate">新增商品</ElButton>
        </div>
        <ElTable :data="products" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn label="商品名称" min-width="200">
            <template #default="{ row }">
              <div style="display: flex; align-items: center; gap: 8px">
                <SafeImage :src="row.iconUrl" :alt="row.title" style="width: 26px; height: 26px; border-radius: 6px; flex-shrink: 0" />
                <span>{{ row.title }}</span>
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn prop="cardVariant" label="卡片变体" width="140" />
          <ElTableColumn prop="salesCount" label="销量" width="80" />
          <ElTableColumn label="状态" width="80">
            <template #default="{ row }"><ElTag :type="row.status === 1 ? 'success' : 'info'">{{ row.status === 1 ? '上架' : '下架' }}</ElTag></template>
          </ElTableColumn>
          <ElTableColumn label="SKU / 实时库存">
            <template #default="{ row }">
              <div v-for="s in row.skus" :key="s.id" style="font-size: 12px">
                #{{ s.id }} {{ s.skuName }} — ¥{{ s.price }}（库存 {{ s.availableStock }}）
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="操作" width="90">
            <template #default="{ row }"><ElButton link type="primary" @click="openEdit(row)">编辑</ElButton></template>
          </ElTableColumn>
        </ElTable>
      </ElTabPane>
      <ElTabPane label="分类管理">
        <ElTable :data="categories" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="code" label="编码" width="120" />
          <ElTableColumn prop="name" label="名称" />
          <ElTableColumn prop="groupType" label="分组" width="120" />
          <ElTableColumn prop="sortOrder" label="排序" width="80" />
        </ElTable>
      </ElTabPane>
    </ElTabs>

    <ElDialog v-model="prodDialog" title="商品编辑" width="560px">
      <ElForm label-width="90px">
        <ElFormItem label="商品名称"><ElInput v-model="editProd.title" /></ElFormItem>
        <ElFormItem label="简介"><ElInput v-model="editProd.subtitle" /></ElFormItem>
        <ElFormItem label="所属分类">
          <ElSelect v-model="editProd.categoryId" style="width: 100%">
            <ElOption v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="卡片变体">
          <ElSelect v-model="editProd.cardVariant" style="width: 100%">
            <ElOption label="STANDARD（标准）" value="STANDARD" />
            <ElOption label="ACCOUNT_MASKED（区域账号脱敏）" value="ACCOUNT_MASKED" />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="排序"><ElInputNumber v-model="editProd.sortOrder" /></ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="editProd.status" style="width: 100%">
            <ElOption label="上架" :value="1" />
            <ElOption label="下架" :value="0" />
          </ElSelect>
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="prodDialog = false">取消</ElButton>
        <ElButton type="danger" @click="saveProduct">保存</ElButton>
      </template>
    </ElDialog>
  </ElCard>
</template>
