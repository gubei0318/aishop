<script setup lang="ts">
import { ref, computed, watch, onUnmounted } from 'vue'
import QRCode from 'qrcode'
import { orderApi } from '@/api/order'
import { useOrderPolling } from '@/composables/useOrderPolling'
import { useToast } from '@/composables/useToast'
import type { CreateOrderVO, ProductCardItem } from '@/types'
import SafeImage from './SafeImage.vue'

const props = defineProps<{
  open: boolean
  product: ProductCardItem | null
  skuId: number | null
  skuName?: string
  unitPrice: number
  quantity: number
}>()
const emit = defineEmits<{ (e: 'close'): void; (e: 'delivered'): void }>()

const toast = useToast()
const polling = useOrderPolling()
const dialogRef = ref<HTMLDialogElement | null>(null)

const phone = ref('')
const consentAccepted = ref(false)
const submitting = ref(false)
const errorMsg = ref('')
const createdOrder = ref<CreateOrderVO | null>(null)
const qrDataUrl = ref('')
const orderStatus = ref('')
const deliveredCards = ref<string[]>([])
const remainSeconds = ref(0)
let countdownTimer: ReturnType<typeof setInterval> | null = null

const isHtmlPay = computed(() => createdOrder.value?.payType === 'html')
const canOpenJumpUrl = computed(() => {
  const u = createdOrder.value?.payCodeUrl || ''
  return !isHtmlPay.value && /^https?:\/\//i.test(u)
})
const totalAmount = computed(() => (Number(props.unitPrice) * props.quantity).toFixed(2))
const canSubmit = computed(() => consentAccepted.value && /^1[3-9]\d{9}$/.test(phone.value) && !submitting.value && !createdOrder.value)
const countdownText = computed(() => {
  const m = Math.floor(remainSeconds.value / 60)
  const s = remainSeconds.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

function resetState() {
  polling.stop()
  if (countdownTimer) { clearInterval(countdownTimer); countdownTimer = null }
  errorMsg.value = ''
  createdOrder.value = null
  qrDataUrl.value = ''
  orderStatus.value = ''
  deliveredCards.value = []
  submitting.value = false
  consentAccepted.value = false
  remainSeconds.value = 0
}

watch(
  () => props.open,
  (val) => {
    if (val) {
      resetState()
      dialogRef.value?.showModal()
    } else {
      resetState()
      dialogRef.value?.close()
    }
  }
)

function startCountdown(expireIso: string) {
  if (countdownTimer) clearInterval(countdownTimer)
  const target = new Date(expireIso).getTime()
  const tick = () => {
    remainSeconds.value = Math.max(0, Math.floor((target - Date.now()) / 1000))
    if (remainSeconds.value === 0 && countdownTimer) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }
  tick()
  countdownTimer = setInterval(tick, 1000)
}

async function handleAuthorizeAndCreate() {
  errorMsg.value = ''
  if (!/^1[3-9]\d{9}$/.test(phone.value)) {
    errorMsg.value = '请输入正确的 11 位手机号'
    return
  }
  if (!consentAccepted.value) {
    errorMsg.value = '请先勾选同意使用该手机号接收发货及订单通知'
    return
  }
  const skuId = props.skuId || props.product?.defaultSkuId
  if (!skuId) return

  submitting.value = true
  try {
    const idemKey = `ord-${Date.now()}-${Math.random().toString(36).slice(2, 8)}`
    const res = await orderApi.create(
      { skuId, quantity: props.quantity, contactPhone: phone.value, consentAccepted: true },
      idemKey
    )
    if (res.code !== 200) {
      errorMsg.value = res.msg || '下单失败'
      return
    }
    createdOrder.value = res.data
    orderStatus.value = res.data.status
    if (res.data.payType === 'html') {
      qrDataUrl.value = ''
    } else if (res.data.payCodeUrl) {
      qrDataUrl.value = await QRCode.toDataURL(res.data.payCodeUrl, { width: 220, margin: 1 })
    }
    startCountdown(res.data.expireTime)

    polling.start(res.data.orderNo, res.data.pollToken, async (s) => {
      orderStatus.value = s.status
      if (s.status === 'DELIVERED') {
        const rev = await orderApi.reveal(res.data.orderNo, { pollToken: res.data.pollToken })
        if (rev.code === 200) {
          deliveredCards.value = rev.data.cards
        }
        emit('delivered')
      }
    })
  } catch (e: any) {
    errorMsg.value = e.message || '下单异常'
  } finally {
    submitting.value = false
  }
}

async function handleMockPay() {
  if (!createdOrder.value) return
  try {
    await orderApi.mockConfirm(createdOrder.value.orderNo)
    toast.show('已触发开发模拟支付回调，正在自动发货…')
  } catch (e: any) {
    toast.show(e.message || '模拟支付失败')
  }
}

function openHtmlPayWindow() {
  const html = createdOrder.value?.payCodeUrl || ''
  if (!html) return
  const win = window.open('', '_blank', 'noopener,noreferrer')
  if (!win) {
    toast.show('浏览器拦截了弹窗，请允许弹窗后重试')
    return
  }
  win.document.open()
  win.document.write(html)
  win.document.close()
}

async function copyCard(text: string) {
  try {
    await navigator.clipboard.writeText(text)
    toast.show('已复制发货内容')
  } catch {
    toast.show('复制失败，请手动选中复制')
  }
}

onUnmounted(resetState)
</script>

<template>
  <dialog ref="dialogRef" class="modal-dialog buy-dialog" aria-labelledby="buy-modal-title" @close="emit('close')">
    <button type="button" class="close-btn" aria-label="关闭" @click="emit('close')">×</button>

    <div v-if="product" class="buy-grid">
      <div class="buy-left">
        <h1 id="buy-modal-title">商品信息</h1>
        <div class="prod-summary">
          <SafeImage :src="product.iconUrl" :alt="product.title" class="thumb" />
          <div>
            <div class="prod-title">{{ product.title }}</div>
            <div class="prod-sub">
              <span v-if="skuName">{{ skuName }} · </span>× {{ quantity }}
            </div>
          </div>
        </div>

        <ul class="hl-list">
          <li v-for="h in (product.highlights?.length ? product.highlights : ['官方正品', '账号质保', '自动发货', '售后支持']).slice(0, 4)" :key="h">
            <span>✓</span> {{ h }}
          </li>
        </ul>

        <div class="amount-row">
          <span>应付金额</span>
          <strong>¥{{ createdOrder ? Number(createdOrder.totalAmount).toFixed(2) : totalAmount }}</strong>
        </div>

        <form @submit.prevent="handleAuthorizeAndCreate">
          <div class="field-group">
            <label for="checkout-phone">手机号 <span aria-hidden="true">*</span></label>
            <input
              id="checkout-phone"
              v-model="phone"
              class="field-input"
              type="text"
              inputmode="numeric"
              maxlength="11"
              autocomplete="tel"
              placeholder="请输入 11 位手机号"
              aria-describedby="checkout-phone-help"
              :disabled="Boolean(createdOrder)"
            />
            <span id="checkout-phone-help" class="helper">用于接收商品与订单通知</span>
          </div>

          <label class="consent-row">
            <input v-model="consentAccepted" type="checkbox" :disabled="Boolean(createdOrder)" />
            <span>授权同意使用该手机号接收发货及订单通知</span>
          </label>

          <p v-if="errorMsg" class="field-error" role="alert">{{ errorMsg }}</p>

          <button
            v-if="!createdOrder"
            type="submit"
            class="btn-primary full"
            :disabled="!canSubmit"
          >
            {{ submitting ? '正在锁卡并创建订单…' : '授权同意' }}
          </button>
          <div v-else class="authorized-badge">已授权并锁定库存，请扫码完成支付</div>
        </form>
      </div>

      <div class="buy-right">
        <h2 class="pay-channel-title">支付宝支付</h2>

        <template v-if="orderStatus === 'DELIVERED'">
          <div class="delivered-box">
            <div class="delivered-icon">✓</div>
            <h3>支付成功 · 已自动发货</h3>
            <p class="order-no-label">订单号：{{ createdOrder?.orderNo }}</p>
            <div v-for="(c, i) in deliveredCards" :key="i" class="card-result">
              <code>{{ c }}</code>
              <button type="button" class="btn-ghost sm" @click="copyCard(c)">复制</button>
            </div>
            <p class="helper">后续可在顶部「手机号查询订单」中随时提取。</p>
          </div>
        </template>

        <template v-else-if="orderStatus === 'EXPIRED'">
          <div class="qr-locked">
            <span>订单已超时关闭，锁定库存已释放</span>
          </div>
        </template>

        <template v-else-if="orderStatus === 'PAID_NEED_MANUAL'">
          <div class="qr-locked">
            <span>已收到付款，库存补充中，请联系群内客服快速人工补发（订单号：{{ createdOrder?.orderNo }}）</span>
          </div>
        </template>

        <template v-else-if="createdOrder && isHtmlPay">
          <div class="qr-locked">
            <span>当前通道需在支付宝收银台完成支付</span>
          </div>
          <button type="button" class="btn-primary pay-html-btn" @click="openHtmlPayWindow">
            打开支付宝支付页面 ↗
          </button>
          <p class="order-no-label">订单号 <strong>{{ createdOrder.orderNo }}</strong></p>
          <p class="countdown">请在 <b>{{ countdownText }}</b> 内完成支付</p>
          <p class="helper">支付成功后返回本页将自动发货</p>
        </template>

        <template v-else-if="createdOrder && qrDataUrl">
          <div class="qr-active-box">
            <img :src="qrDataUrl" alt="支付宝支付二维码" class="qr-canvas" />
          </div>
          <p class="order-no-label">订单号 <strong>{{ createdOrder.orderNo }}</strong></p>
          <p class="countdown">请在 <b>{{ countdownText }}</b> 内完成支付</p>
          <p class="helper">请使用支付宝扫一扫付款，支付成功后自动发货</p>
          <a
            v-if="canOpenJumpUrl"
            :href="createdOrder.payCodeUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="btn-ghost pay-jump-btn"
          >
            如无法扫码，点击前往支付页 ↗
          </a>
          <button
            v-if="createdOrder.mockPayEnabled"
            type="button"
            class="btn-ghost mock-btn"
            @click="handleMockPay"
          >
            [开发模式] 模拟支付成功回调
          </button>
        </template>

        <template v-else>
          <div class="qr-locked" aria-label="授权后查看收款码">
            <div class="qr-blur-pattern" />
            <span class="lock-tip">授权后查看收款码</span>
          </div>
          <p class="helper">授权后即可扫码支付</p>
          <p class="helper">支付成功后将自动确认</p>
        </template>
      </div>
    </div>
  </dialog>
</template>

<style scoped>
.buy-dialog {
  width: 760px;
  position: relative;
}
.close-btn {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: #F3F4F6;
  font-size: 20px;
  z-index: 2;
}
.buy-grid {
  display: grid;
  grid-template-columns: 1.1fr 0.9fr;
}
.buy-left {
  padding: 24px;
  border-right: 1px solid var(--border-subtle);
}
.buy-left h1, .buy-right h2 {
  margin: 0 0 14px;
  font-size: 17px;
}
.prod-summary {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px;
  background: #F9FAFB;
  border-radius: 10px;
  margin-bottom: 12px;
}
.thumb {
  width: 48px;
  height: 48px;
  border-radius: 10px;
}
.prod-title {
  font-weight: 700;
  font-size: 15px;
}
.prod-sub {
  font-size: 12px;
  color: var(--text-secondary);
}
.hl-list {
  margin: 0 0 14px;
  padding: 0;
  list-style: none;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  font-size: 12px;
  color: var(--text-secondary);
}
.hl-list span {
  color: var(--color-success);
  font-weight: 700;
}
.amount-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 10px 0;
  border-top: 1px dashed var(--border-subtle);
  border-bottom: 1px dashed var(--border-subtle);
  margin-bottom: 14px;
}
.amount-row strong {
  font-size: 22px;
  color: var(--color-primary);
  font-variant-numeric: tabular-nums;
}
.helper {
  font-size: 12px;
  color: var(--text-muted);
}
.consent-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 13px;
  margin-bottom: 14px;
  cursor: pointer;
}
.consent-row input {
  accent-color: var(--color-primary);
  width: 16px;
  height: 16px;
}
.full { width: 100%; }
.authorized-badge {
  background: var(--color-success-soft);
  color: var(--color-success);
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  text-align: center;
}
.pay-channel-title {
  color: #1677FF;
  font-weight: 700;
}
.buy-right {
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  background: #FAFAFC;
}
.qr-locked {
  position: relative;
  width: 210px;
  height: 210px;
  border-radius: 14px;
  border: 1px dashed #D1D5DB;
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  margin-bottom: 14px;
  overflow: hidden;
}
.qr-blur-pattern {
  position: absolute;
  inset: 16px;
  background: repeating-linear-gradient(45deg, #E5E7EB, #E5E7EB 8px, #F3F4F6 8px, #F3F4F6 16px);
  filter: blur(6px);
}
.lock-tip {
  position: relative;
  background: rgba(17, 24, 39, 0.8);
  color: #fff;
  padding: 8px 14px;
  border-radius: var(--radius-pill);
  font-size: 13px;
  font-weight: 600;
}
.qr-active-box {
  background: #fff;
  padding: 12px;
  border-radius: 12px;
  border: 1px solid var(--border-subtle);
  margin-bottom: 12px;
}
.qr-canvas {
  display: block;
  width: 190px;
  height: 190px;
}
.order-no-label {
  font-size: 12px;
  color: var(--text-secondary);
  margin: 4px 0;
}
.countdown {
  font-size: 13px;
  color: var(--color-warn);
  margin: 4px 0;
}
.pay-jump-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  margin-top: 10px;
  font-size: 12px;
  padding: 6px 12px;
}
.pay-html-btn {
  margin-bottom: 10px;
  padding: 9px 18px;
  font-size: 13px;
}
.mock-btn {
  margin-top: 12px;
  font-size: 12px;
  border-color: var(--color-info);
  color: var(--color-info);
}
.delivered-box {
  width: 100%;
}
.delivered-icon {
  width: 48px;
  height: 48px;
  margin: 0 auto 10px;
  border-radius: 50%;
  background: var(--color-success-soft);
  color: var(--color-success);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  font-weight: 800;
}
.delivered-box h3 {
  margin: 0 0 8px;
  color: var(--color-success);
}
.card-result {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  background: #fff;
  border: 1px solid var(--border-subtle);
  border-radius: 8px;
  padding: 8px 10px;
  margin: 8px 0;
  text-align: left;
}
.card-result code {
  font-size: 12px;
  word-break: break-all;
}
.btn-ghost.sm {
  padding: 4px 10px;
  font-size: 12px;
  flex-shrink: 0;
}
@media (max-width: 720px) {
  .buy-grid {
    grid-template-columns: 1fr;
  }
  .buy-left {
    border-right: none;
    border-bottom: 1px solid var(--border-subtle);
  }
}
</style>
