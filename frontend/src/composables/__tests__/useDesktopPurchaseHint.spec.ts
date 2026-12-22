import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useDesktopPurchaseHint, isMobileViewport } from '../useDesktopPurchaseHint'

describe('useDesktopPurchaseHint', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  it('blocks purchase on mobile viewport when mobile_checkout_enabled is false', () => {
    expect(isMobileViewport(390)).toBe(true)
    expect(isMobileViewport(1440)).toBe(false)
    Object.defineProperty(window, 'innerWidth', { value: 390, configurable: true })
    const { showHint, guardPurchase } = useDesktopPurchaseHint()
    let allowed = false
    const result = guardPurchase(() => { allowed = true })
    expect(result).toBe(false)
    expect(allowed).toBe(false)
    expect(showHint.value).toBe(true)
  })
})
