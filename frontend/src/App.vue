<script setup lang="ts">
import { useToast } from '@/composables/useToast'

const { toastMessage } = useToast()
</script>

<template>
  <router-view />
  <div v-if="toastMessage" class="store-toast" role="status" aria-live="polite">
    {{ toastMessage }}
  </div>
</template>
