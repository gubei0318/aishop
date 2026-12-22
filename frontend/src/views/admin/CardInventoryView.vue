<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTable, ElTableColumn, ElButton, ElTag, ElDialog, ElForm, ElFormItem, ElInput, ElInputNumber, ElMessage } from 'element-plus'
import { adminApi } from '@/api/admin'
import { useAdminStore } from '@/store/admin'

const adminStore = useAdminStore()
const list = ref<any[]>([])
const total = ref(0)
const importDialog = ref(false)
const importForm = ref({ skuId: 6, rawText: '' })

async function load() {
  const res = await adminApi.cards({ pageNum: 1, pageSize: 50 })
  if (res.code === 200) {
    list.value = res.data.records
    total.value = res.data.total
  }
}

async function doImport() {
  const res = await adminApi.importCards(importForm.value)
  if (res.code === 200) {
    ElMessage.success(`导入完成：新增 ${res.data.importedCount}，去重跳过 ${res.data.skippedDuplicateCount}，失败 ${res.data.failedCount}`)
    importDialog.value = false
    importForm.value.rawText = ''
    await load()
  } else {
    ElMessage.error(res.msg)
  }
}

async function doInvalid(id: number) {
  const res = await adminApi.invalidCard(id)
  if (res.code === 200) {
    ElMessage.success('已作废')
    await load()
  } else {
    ElMessage.error(res.msg)
  }
}

onMounted(load)
</script>

<template>
  <ElCard header="加密卡密库存池（列表仅展示脱敏掩码，严禁明文）">
    <div style="margin-bottom: 12px; display: flex; justify-content: space-between">
      <ElButton v-if="adminStore.hasPermi('card:import')" type="danger" @click="importDialog = true">批量加密导入</ElButton>
      <span style="font-size: 13px; color: #6B7280">共 {{ total }} 条卡密</span>
    </div>
    <ElTable :data="list" border size="small">
      <ElTableColumn prop="id" label="ID" width="70" />
      <ElTableColumn prop="skuId" label="SKU ID" width="80" />
      <ElTableColumn prop="contentMask" label="脱敏预览" />
      <ElTableColumn prop="keyVersion" label="密钥版本" width="90" />
      <ElTableColumn label="状态" width="110">
        <template #default="{ row }">
          <ElTag :type="row.status === 'AVAILABLE' ? 'success' : row.status === 'LOCKED' ? 'warning' : 'info'">{{ row.status }}</ElTag>
        </template>
      </ElTableColumn>
      <ElTableColumn prop="createTime" label="入库时间" width="170" />
      <ElTableColumn label="操作" width="100">
        <template #default="{ row }">
          <ElButton
            v-if="adminStore.hasPermi('card:invalid') && row.status === 'AVAILABLE'"
            link
            type="danger"
            @click="doInvalid(row.id)"
          >
            作废
          </ElButton>
        </template>
      </ElTableColumn>
    </ElTable>

    <ElDialog v-model="importDialog" title="批量导入卡密（AES-256-GCM 加密 + SHA-256 去重）" width="520px">
      <ElForm label-width="80px">
        <ElFormItem label="SKU ID"><ElInputNumber v-model="importForm.skuId" :min="1" /></ElFormItem>
        <ElFormItem label="卡密内容">
          <ElInput v-model="importForm.rawText" type="textarea" :rows="8" placeholder="每行一条卡密，自动跳过空行与重复项" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="importDialog = false">取消</ElButton>
        <ElButton type="danger" @click="doImport">加密入库</ElButton>
      </template>
    </ElDialog>
  </ElCard>
</template>
