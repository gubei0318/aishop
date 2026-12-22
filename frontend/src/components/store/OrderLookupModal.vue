<script setup lang="ts">
import { ref, watch } from 'vue'
import { storeApi } from '@/api/store'
import { orderApi } from '@/api/order'
import { useToast } from '@/composables/useToast'
import type { CaptchaVO, OrderLookupItem } from '@/types'

const props = defineProps<{ open: boolean; initialPhone: string }>()
const emit = defineEmits<{ (e: 'close'): void }>()

const toast = useToast()
const dialogRef = ref<HTMLDialogElement | null>(null)
const phone = ref('')
const orderNo = ref('')
const captcha = ref<CaptchaVO | null>(null)
const captchaCode = ref('')
const loading = ref(false)
const errorMsg = ref('')
const lookupToken = ref('')
const records = ref<OrderLookupItem[]>([])
const searched = ref(false)
const revealed = ref<Record<string, string[]>>({})

async function refreshCaptcha() {
  try {
    const res = await storeApi.captcha()
    if (res.code === 200) {
      captcha.value = res.data
      captchaCode.value = ''
    }
  } catch (e: any) {
    errorMsg.value = e.message
  }
}

watch(
  () => props.open,
  async (val) => {
    if (val) {
      phone.value = props.initialPhone || ''
      orderNo.value = ''
      errorMsg.value = ''
      records.value = []
      revealed.value = {}
      searched.value = false
      lookupToken.value = ''
      dialogRef.value?.showModal()
      await refreshCaptcha()
    } else {
      dialogRef.value?.close()
    }
  }
)

async function handleQuery() {
  errorMsg.value = ''
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    errorMsg.value = '请输入正确的 11 位手机号'
    return
  }
  if (!captcha.value || !captchaCode.value.trim()) {
    errorMsg.value = '请输入图形验证码'
    return
  }
  loading.value = true
  try {
    const res = await orderApi.lookup({
      phone: phone.value,
      orderNo: orderNo.value.trim() || undefined,
      captchaId: captcha.value.captchaId,
      captchaCode: captchaCode.value.trim(),
    })
    if (res.code !== 200) {
      errorMsg.value = res.msg
      await refreshCaptcha()
      return
    }
    lookupToken.value = res.data.lookupToken
    records.value = res.data.records
    searched.value = true
    await refreshCaptcha()
  } catch (e: any) {
    errorMsg.value = e.message
    await refreshCaptcha()
  } finally {
    loading.value = false
  }
}

async function handleReveal(no: string) {
  try {
    const res = await orderApi.reveal(no, { lookupToken: lookupToken.value })
    if (res.code === 200) {
      revealed.value[no] = res.data.cards
    } else {
      toast.show(res.msg)
    }
  } catch (e: any) {
    toast.show(e.message)
  }
}

async function copyText(t: string) {
  try {
    await navigator.clipboard.writeText(t)
    toast.show('已复制')
  } catch {
    toast.show('复制失败')
  }
}
</script>

<template>
  <dialog ref="dialogRef" class="modal-dialog lookup-dialog" closedby="any" aria-labelledby="lookup-title" @close="emit('close')">
    <div class="lookup-body">
      <button type="button" class="close-btn" aria-label="关闭" @click="emit('close')">×</button>
      <h1 id="lookup-title">手机号查询订单</h1>
      <p class="sub">为保护订单隐私，查询需通过图形验证码校验；查看明文卡密将计入安全审计。</p>

      <form class="lookup-form" @submit.prevent="handleQuery">
        <div class="field-group">
          <label for="lookup-phone">手机号</label>
          <input id="lookup-phone" v-model="phone" class="field-input" type="text" inputmode="numeric" maxlength="11" placeholder="11 位下单手机号" />
        </div>
        <div class="field-group">
          <label for="lookup-orderno">订单号（可选）</label>
          <input id="lookup-orderno" v-model="orderNo" class="field-input" type="text" maxlength="18" placeholder="精确筛选 18 位订单号" />
        </div>
        <div class="field-group">
          <label for="lookup-captcha">图形验证码</label>
          <div class="captcha-row">
            <input id="lookup-captcha" v-model="captchaCode" class="field-input" type="text" maxlength="6" placeholder="请输入验证码" autocomplete="off" />
            <button v-if="captcha" type="button" class="captcha-btn" aria-label="点击刷新验证码" @click="refreshCaptcha">
              <img :src="captcha.imageBase64" alt="图形验证码" />
            </button>
          </div>
        </div>
        <p v-if="errorMsg" class="field-error" role="alert">{{ errorMsg }}</p>
        <button type="submit" class="btn-primary full" :disabled="loading">
          {{ loading ? '查询中…' : '立即查询' }}
        </button>
      </form>

      <div v-if="searched" class="results">
        <div v-if="records.length === 0" class="empty">未查询到匹配订单</div>
        <div v-for="item in records" :key="item.orderNo" class="order-item">
          <div class="row-top">
            <strong>{{ item.productTitle }}</strong>
            <span class="chip chip-blue">{{ item.status }}</span>
          </div>
          <div class="meta">订单号：{{ item.orderNo }} · {{ item.skuName }} × {{ item.quantity }} · ¥{{ Number(item.totalAmount).toFixed(2) }}</div>
          <div class="meta">手机号：{{ item.maskedPhone }} · 下单时间：{{ item.createTime }}</div>

          <div v-if="item.status === 'DELIVERED'" class="card-section">
            <template v-if="revealed[item.orderNo]">
              <div v-for="(c, i) in revealed[item.orderNo]" :key="i" class="plain-row">
                <code>{{ c }}</code>
                <button type="button" class="btn-ghost sm" @click="copyText(c)">复制</button>
              </div>
            </template>
            <template v-else>
              <div class="mask-row">
                <span>凭证预览：{{ item.maskedCards.join(' , ') || '****' }}</span>
                <button type="button" class="btn-primary sm" @click="handleReveal(item.orderNo)">查看卡密</button>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>
  </dialog>
</template>

<style scoped>
.lookup-dialog {
  width: 520px;
}
.lookup-body {
  position: relative;
  padding: 24px;
  overflow-y: auto;
}
.close-btn {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 50%;
  background: #F3F4F6;
  font-size: 18px;
}
.lookup-body h1 { margin: 0 0 6px; font-size: 18px; }
.sub { margin: 0 0 16px; font-size: 12px; color: var(--text-muted); }
.captcha-row { display: flex; gap: 10px; align-items: center; }
.captcha-row input { flex: 1; }
.captcha-btn { padding: 0; border: 1px solid var(--border-subtle); border-radius: 8px; overflow: hidden; background: #fff; }
.captcha-btn img { display: block; height: 42px; width: 120px; }
.full { width: 100%; }
.results { margin-top: 18px; display: flex; flex-direction: column; gap: 10px; }
.empty { text-align: center; color: var(--text-muted); padding: 18px 0; font-size: 13px; }
.order-item { border: 1px solid var(--border-subtle); border-radius: 10px; padding: 12px; background: #FAFAFC; }
.row-top { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.meta { font-size: 12px; color: var(--text-secondary); margin-bottom: 3px; }
.card-section { margin-top: 8px; padding-top: 8px; border-top: 1px dashed var(--border-subtle); }
.mask-row, .plain-row { display: flex; justify-content: space-between; align-items: center; gap: 8px; font-size: 12px; }
.plain-row code { word-break: break-all; background: #fff; padding: 4px 8px; border-radius: 6px; border: 1px solid var(--border-subtle); flex: 1; }
.sm { padding: 5px 10px; font-size: 12px; }
</style>
