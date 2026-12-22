import { ref, onUnmounted } from 'vue'
import { orderApi } from '@/api/order'
import type { OrderStatusVO } from '@/types'

export function useOrderPolling() {
  const latest = ref<OrderStatusVO | null>(null)
  let timer: ReturnType<typeof setInterval> | null = null

  function stop() {
    if (timer) {
      clearInterval(timer)
      timer = null
    }
  }

  function start(orderNo: string, pollToken: string, onPaid?: (s: OrderStatusVO) => void) {
    stop()
    const tick = async () => {
      try {
        const res = await orderApi.status(orderNo, pollToken)
        if (res.code === 200) {
          latest.value = res.data
          if (['DELIVERED', 'EXPIRED', 'PAID_NEED_MANUAL', 'REFUNDED'].includes(res.data.status)) {
            stop()
            onPaid?.(res.data)
          }
        }
      } catch {
        // retry on next interval
      }
    }
    void tick()
    timer = setInterval(tick, 3000)
  }

  onUnmounted(stop)
  return { latest, start, stop }
}
