<script setup lang="ts">
import { ref, watch } from 'vue'

const props = defineProps<{ src?: string; alt: string }>()
const PLACEHOLDER = '/images/product-placeholder.svg'
const ASSET_VERSION = '20261222'

function normalizeSrc(src?: string): string {
  if (!src) return PLACEHOLDER
  if (src.startsWith('/api/v1/public/assets/') && !src.includes('?')) {
    return `${src}?v=${ASSET_VERSION}`
  }
  return src
}

const currentSrc = ref(normalizeSrc(props.src))

watch(
  () => props.src,
  (val) => {
    currentSrc.value = normalizeSrc(val)
  }
)

function onError() {
  if (currentSrc.value !== PLACEHOLDER) {
    currentSrc.value = PLACEHOLDER
  }
}
</script>

<template>
  <img :src="currentSrc" :alt="alt" loading="lazy" @error="onError" />
</template>
