<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { taskApi } from '@/api/order'
import { useMemberStore } from '@/store/member'
import { useToast } from '@/composables/useToast'
import type { TaskItem } from '@/types'

const router = useRouter()
const memberStore = useMemberStore()
const toast = useToast()

const activeCount = ref(0)
const completedOrPaidCount = ref(0)
const records = ref<TaskItem[]>([])
const loading = ref(false)
const submittingId = ref<number | null>(null)
const noteMap = ref<Record<number, string>>({})
const fileMap = ref<Record<number, File | null>>({})

async function load() {
  loading.value = true
  try {
    const res = await taskApi.list()
    if (res.code === 200) {
      activeCount.value = res.data.activeCount
      completedOrPaidCount.value = res.data.completedOrPaidCount
      records.value = res.data.records
    }
  } finally {
    loading.value = false
  }
}

function onFileChange(taskId: number, e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0] || null
  fileMap.value[taskId] = f
}

async function handleSubmit(task: TaskItem) {
  if (!memberStore.isLoggedIn) {
    toast.show('请先登录后提交任务截图')
    router.push('/login?redirect=/task-hall')
    return
  }
  const file = fileMap.value[task.id]
  if (!file) {
    toast.show('请先选择凭证截图（PNG/JPG/WebP，≤ 5MB）')
    return
  }
  submittingId.value = task.id
  try {
    const up = await taskApi.uploadScreenshot(file)
    if (up.code !== 200) {
      toast.show(up.msg)
      return
    }
    const sub = await taskApi.submit(task.id, {
      screenshotUrl: up.data.url,
      payoutNote: noteMap.value[task.id] || '',
    })
    if (sub.code === 200) {
      toast.show('提交成功，等待管理员审核')
      await load()
    } else {
      toast.show(sub.msg)
    }
  } catch (e: any) {
    toast.show(e.message)
  } finally {
    submittingId.value = null
  }
}

onMounted(load)
</script>

<template>
  <div class="task-hall-wrap">
    <section class="container task-hall-inner">
      <div class="hall-head">
        <h1>任务大厅</h1>
        <p>完成任务并提交截图，审核通过后统一返现</p>
      </div>

      <div class="stat-grid">
        <div class="stat-card">
          <strong>{{ activeCount }}</strong>
          <span>进行中任务</span>
        </div>
        <div class="stat-card">
          <strong>{{ completedOrPaidCount }}</strong>
          <span>已完成/已返现</span>
        </div>
      </div>

      <div v-if="loading" class="empty-card">加载中…</div>
      <div v-else-if="!records.length" class="empty-card">
        <div class="empty-icon" aria-hidden="true">🎯</div>
        <h2>暂无进行中的任务</h2>
        <p>新任务上线后将在此展示，敬请期待</p>
        <router-link to="/ai-tools" class="btn-primary btn-pill">先去逛逛 AI 工具账号</router-link>
      </div>

      <div v-else class="task-list">
        <article v-for="t in records" :key="t.id" class="task-card">
          <div class="task-top">
            <div>
              <h2>{{ t.title }}</h2>
              <p>{{ t.description }}</p>
            </div>
            <div class="reward">+¥{{ Number(t.rewardAmount).toFixed(2) }}</div>
          </div>

          <div v-if="t.mySubmission" class="sub-status">
            <span class="chip chip-blue">审核状态：{{ t.mySubmission.auditStatus }}</span>
            <span class="chip chip-green">返现状态：{{ t.mySubmission.payoutStatus }}</span>
            <span v-if="t.mySubmission.rejectReason" class="reject">驳回原因：{{ t.mySubmission.rejectReason }}</span>
          </div>

          <div v-else class="submit-row">
            <input type="file" accept="image/png,image/jpeg,image/webp" @change="(e) => onFileChange(t.id, e)" />
            <input v-model="noteMap[t.id]" class="note-input" type="text" placeholder="收款备注（如微信号/支付宝）" />
            <button type="button" class="btn-primary" :disabled="submittingId === t.id" @click="handleSubmit(t)">
              {{ submittingId === t.id ? '提交中…' : '提交截图' }}
            </button>
          </div>
        </article>
      </div>
    </section>
  </div>
</template>

<style scoped>
.task-hall-wrap {
  background: var(--bg-task-hall);
  min-height: 70vh;
  padding: 28px 0 48px;
}
.hall-head h1 { margin: 0 0 6px; font-size: 26px; }
.hall-head p { margin: 0 0 20px; font-size: 14px; color: var(--text-secondary); }
.stat-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 240px));
  gap: 16px;
  margin-bottom: 24px;
}
.stat-card {
  background: #fff;
  border: 1px solid #F3E8D8;
  border-radius: 14px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.stat-card strong { font-size: 28px; color: var(--color-primary); }
.stat-card span { font-size: 13px; color: var(--text-secondary); }
.empty-card {
  background: #fff;
  border: 1px solid #F3E8D8;
  border-radius: 18px;
  padding: 64px 20px;
  text-align: center;
}
.empty-icon { font-size: 48px; margin-bottom: 10px; }
.empty-card h2 { margin: 0 0 8px; font-size: 18px; }
.empty-card p { margin: 0 0 22px; font-size: 14px; color: var(--text-muted); }
.task-list { display: flex; flex-direction: column; gap: 16px; }
.task-card { background: #fff; border: 1px solid #F3E8D8; border-radius: 14px; padding: 20px; }
.task-top { display: flex; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.task-top h2 { margin: 0 0 6px; font-size: 17px; }
.task-top p { margin: 0; font-size: 14px; color: var(--text-secondary); }
.reward { font-size: 22px; font-weight: 800; color: var(--color-primary); white-space: nowrap; }
.sub-status { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.reject { font-size: 13px; color: var(--color-primary); }
.submit-row { display: flex; flex-wrap: wrap; gap: 10px; align-items: center; }
.note-input { border: 1px solid #D1D5DB; border-radius: 8px; padding: 8px 12px; min-width: 220px; }
</style>
