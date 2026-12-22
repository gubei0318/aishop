<script setup lang="ts">
import { ref, onMounted, onUnmounted } from 'vue'
import { useSiteConfigStore } from '@/store/siteConfig'
import { useToast } from '@/composables/useToast'
import { bindLightDismissFallback } from '@/utils/dialog'
import SafeImage from './SafeImage.vue'

const siteConfig = useSiteConfigStore()
const toast = useToast()
const dialogRef = ref<HTMLDialogElement | null>(null)
let cleanup: (() => void) | null = null

function open() {
  dialogRef.value?.showModal()
}
function close() {
  dialogRef.value?.close()
}
async function copyGroup() {
  const no = siteConfig.config.qq_group_no || ''
  try {
    await navigator.clipboard.writeText(no)
    toast.show('群号已复制：' + no)
  } catch {
    toast.show('复制失败，请手动复制群号：' + no)
  }
}

onMounted(() => {
  cleanup = bindLightDismissFallback(dialogRef.value)
})
onUnmounted(() => cleanup?.())
</script>

<template>
  <button type="button" class="fab-group" aria-label="扫码加入 QQ 售卖群" @click="open">
    <span>加群</span>
  </button>

  <dialog ref="dialogRef" class="modal-dialog group-dialog" closedby="any" aria-labelledby="group-modal-title">
    <div class="group-content">
      <button type="button" class="close-btn" aria-label="关闭" @click="close">×</button>
      <h1 id="group-modal-title">扫码加入 QQ 售卖群</h1>
      <p class="sub">QQ 扫码加入，售后答疑 · 优惠活动</p>
      <SafeImage
        :src="siteConfig.config.qq_group_qr_url"
        alt="AI小铺售卖群二维码"
        class="qr-img"
      />
      <div class="group-row">
        <span>群号：<strong>{{ siteConfig.config.qq_group_no }}</strong></span>
        <button type="button" class="btn-primary copy-btn" @click="copyGroup">复制</button>
      </div>
    </div>
  </dialog>
</template>

<style scoped>
.fab-group {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 40;
  width: 56px;
  height: 56px;
  border-radius: 50%;
  border: none;
  background: var(--color-primary);
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  box-shadow: 0 8px 24px rgba(217, 0, 27, 0.35);
}
.fab-group:hover {
  background: var(--color-primary-hover);
}
.group-dialog {
  width: 340px;
}
.group-content {
  position: relative;
  padding: 28px 24px 24px;
  text-align: center;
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
.group-content h1 {
  margin: 0 0 6px;
  font-size: 18px;
}
.sub {
  margin: 0 0 16px;
  font-size: 13px;
  color: var(--text-secondary);
}
.qr-img {
  width: 200px;
  height: 200px;
  margin: 0 auto 16px;
  border-radius: 12px;
  border: 1px solid var(--border-subtle);
}
.group-row {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 14px;
}
.copy-btn {
  padding: 6px 14px;
  font-size: 13px;
}
</style>
