<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTable, ElTableColumn, ElTag, ElButton, ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/admin'
import { useAdminStore } from '@/store/admin'

const adminStore = useAdminStore()
const list = ref<any[]>([])

async function load() {
  const res = await adminApi.orders({ pageNum: 1, pageSize: 50 })
  if (res.code === 200) list.value = res.data.records
}

async function doRedeliver(orderNo: string) {
  const res = await adminApi.redeliver(orderNo)
  if (res.code === 200) { ElMessage.success('补发成功'); await load() } else ElMessage.error(res.msg)
}

async function doRefund(orderNo: string) {
  const { value } = await ElMessageBox.prompt('请输入退款原因', '人工退款登记', { inputPattern: /\S+/, inputErrorMessage: '退款原因不能为空' })
  const res = await adminApi.refund(orderNo, value)
  if (res.code === 200) { ElMessage.success('已登记退款'); await load() } else ElMessage.error(res.msg)
}

onMounted(load)
</script>

<template>
  <ElCard header="交易订单管理">
    <ElTable :data="list" border size="small">
      <ElTableColumn prop="orderNo" label="订单号" width="175" />
      <ElTableColumn prop="productTitle" label="商品" />
      <ElTableColumn prop="skuName" label="规格" width="110" />
      <ElTableColumn prop="quantity" label="数量" width="60" />
      <ElTableColumn prop="totalAmount" label="金额" width="90" />
      <ElTableColumn prop="maskedPhone" label="脱敏手机" width="120" />
      <ElTableColumn prop="totalViewCount" label="查卡次数" width="80" />
      <ElTableColumn label="状态" width="145">
        <template #default="{ row }">
          <ElTag :type="row.status === 'DELIVERED' ? 'success' : row.status === 'PAID_NEED_MANUAL' ? 'danger' : 'info'">{{ row.status }}</ElTag>
        </template>
      </ElTableColumn>
      <ElTableColumn label="操作" width="150">
        <template #default="{ row }">
          <ElButton v-if="adminStore.hasPermi('order:redeliver') && row.status === 'PAID_NEED_MANUAL'" link type="primary" @click="doRedeliver(row.orderNo)">补发</ElButton>
          <ElButton v-if="adminStore.hasPermi('order:refund') && !['REFUNDED','EXPIRED'].includes(row.status)" link type="danger" @click="doRefund(row.orderNo)">退款</ElButton>
        </template>
      </ElTableColumn>
    </ElTable>
  </ElCard>
</template>
