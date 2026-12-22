import { ref } from 'vue'

const toastMessage = ref('')
let timer: ReturnType<typeof setTimeout> | null = null

export function useToast() {
  function show(msg: string, ms = 2500) {
    toastMessage.value = msg
    if (timer) clearTimeout(timer)
    timer = setTimeout(() => { toastMessage.value = '' }, ms)
  }
  return { toastMessage, show }
}
