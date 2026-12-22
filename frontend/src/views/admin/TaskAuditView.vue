<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElCard, ElTabs, ElTabPane, ElTable, ElTableColumn, ElButton, ElTag, ElDialog, ElForm, ElFormItem, ElInput, ElInputNumber, ElSelect, ElOption, ElMessage, ElMessageBox } from 'element-plus'
import { adminApi } from '@/api/admin'

const tasks = ref<any[]>([])
const submissions = ref<any[]>([])
const dlg = ref(false)
const form = ref<any>({ title: '', description: '', rewardAmount: 10, quota: 20, status: 'ACTIVE' })

async function load() {
  const [t, s] = await Promise.all([adminApi.tasks(), adminApi.submissions()])
  if (t.code === 200) tasks.value = t.data
  if (s.code === 200) submissions.value = s.data
}

async function saveTask() {
  const res = await adminApi.saveTask(form.value)
  if (res.code === 200) { ElMessage.success('已保存'); dlg.value = false; await load() } else ElMessage.error(res.msg)
}

async function audit(id: number, status: 'APPROVED' | 'REJECTED') {
  let reason = ''
  if (status === 'REJECTED') {
    const r = await ElMessageBox.prompt('请输入驳回原因', '驳回审核', { inputPattern: /\S+/, inputErrorMessage: '必填' })
    reason = r.value
  }
  const res = await adminApi.auditSubmission(id, { auditStatus: status, rejectReason: reason })
  if (res.code === 200) { ElMessage.success('已审核'); await load() } else ElMessage.error(res.msg)
}

async function payout(id: number) {
  const res = await adminApi.payoutSubmission(id, '已人工打款')
  if (res.code === 200) { ElMessage.success('已标记已返现'); await load() } else ElMessage.error(res.msg)
}

onMounted(load)
</script>

<template>
  <ElCard>
    <ElTabs>
      <ElTabPane label="任务配置">
        <div style="margin-bottom: 12px"><ElButton type="danger" @click="dlg = true">新建任务</ElButton></div>
        <ElTable :data="tasks" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="title" label="标题" />
          <ElTableColumn prop="rewardAmount" label="返现(元)" width="90" />
          <ElTableColumn prop="approvedCount" label="已通过" width="80" />
          <ElTableColumn prop="quota" label="名额" width="80" />
          <ElTableColumn prop="status" label="状态" width="100" />
        </ElTable>
      </ElTabPane>
      <ElTabPane label="提交与返现审核">
        <ElTable :data="submissions" border size="small">
          <ElTableColumn prop="id" label="ID" width="60" />
          <ElTableColumn prop="taskId" label="任务ID" width="70" />
          <ElTableColumn prop="memberId" label="会员ID" width="70" />
          <ElTableColumn label="截图" width="100">
            <template #default="{ row }"><a :href="row.screenshotUrl" target="_blank">查看截图</a></template>
          </ElTableColumn>
          <ElTableColumn label="审核状态" width="110"><template #default="{ row }"><ElTag>{{ row.auditStatus }}</ElTag></template></ElTableColumn>
          <ElTableColumn label="返现状态" width="110"><template #default="{ row }"><ElTag :type="row.payoutStatus === 'PAID' ? 'success' : 'info'">{{ row.payoutStatus }}</ElTag></template></ElTableColumn>
          <ElTableColumn label="操作" width="220">
            <template #default="{ row }">
              <ElButton v-if="row.auditStatus === 'PENDING'" link type="success" @click="audit(row.id, 'APPROVED')">通过</ElButton>
              <ElButton v-if="row.auditStatus === 'PENDING'" link type="danger" @click="audit(row.id, 'REJECTED')">驳回</ElButton>
              <ElButton v-if="row.auditStatus === 'APPROVED' && row.payoutStatus === 'UNPAID'" link type="primary" @click="payout(row.id)">标记已返现</ElButton>
            </template>
          </ElTableColumn>
        </ElTable>
      </ElTabPane>
    </ElTabs>

    <ElDialog v-model="dlg" title="新建任务" width="480px">
      <ElForm label-width="80px">
        <ElFormItem label="标题"><ElInput v-model="form.title" /></ElFormItem>
        <ElFormItem label="说明"><ElInput v-model="form.description" type="textarea" /></ElFormItem>
        <ElFormItem label="返现金额"><ElInputNumber v-model="form.rewardAmount" :min="0" /></ElFormItem>
        <ElFormItem label="名额"><ElInputNumber v-model="form.quota" :min="0" /></ElFormItem>
        <ElFormItem label="状态">
          <ElSelect v-model="form.status"><ElOption label="ACTIVE" value="ACTIVE" /><ElOption label="DRAFT" value="DRAFT" /></ElSelect>
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton @click="dlg = false">取消</ElButton>
        <ElButton type="danger" @click="saveTask">保存</ElButton>
      </template>
    </ElDialog>
  </ElCard>
</template>
