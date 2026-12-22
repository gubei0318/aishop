import { ref } from 'vue'
import { useSiteConfigStore } from '@/store/siteConfig'

export function isMobileViewport(width: number): boolean {
  return width < 768
}

export function useDesktopPurchaseHint() {
  const showHint = ref(false)
  const siteConfig = useSiteConfigStore()

  function guardPurchase(onAllowed: () => void) {
    const mobileEnabled = siteConfig.config.mobile_checkout_enabled === 'true'
    if (!mobileEnabled && isMobileViewport(window.innerWidth)) {
      showHint.value = true
      return false
    }
    onAllowed()
    return true
  }

  return { showHint, guardPurchase }
}
