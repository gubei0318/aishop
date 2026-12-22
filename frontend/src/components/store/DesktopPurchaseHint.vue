<script setup lang="ts">
import { ref, watch } from 'vue'

const props = defineProps<{ open: boolean }>()
const emit = defineEmits<{ (e: 'close'): void }>()

const dialogRef = ref<HTMLDialogElement | null>(null)

watch(
  () => props.open,
  (val) => {
    if (val) dialogRef.value?.showModal()
    else dialogRef.value?.close()
  }
)
</script>

<template>
  <dialog ref="dialogRef" class="modal-dialog hint-dialog" closedby="any" aria-labelledby="hint-title" @close="emit('close')">
    <div class="hint-body">
      <h1 id="hint-title">请前往网页端购买</h1>
      <p>移动端暂不支持下单支付，请使用电脑浏览器打开本网站，前往网页端完成购买。</p>
      <button type="button" class="btn-primary full" autofocus @click="emit('close')">我知道了</button>
    </div>
  </dialog>
</template>

<style scoped>
.hint-dialog {
  width: 340px;
}
.hint-body {
  padding: 24px;
  text-align: center;
}
.hint-body h1 {
  margin: 0 0 10px;
  font-size: 18px;
}
.hint-body p {
  margin: 0 0 20px;
  font-size: 14px;
  line-height: 1.6;
  color: var(--text-secondary);
}
.full {
  width: 100%;
}
</style>
