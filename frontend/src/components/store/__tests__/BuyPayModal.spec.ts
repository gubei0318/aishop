import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import BuyPayModal from '../BuyPayModal.vue'
import { orderApi } from '@/api/order'

vi.mock('qrcode', () => ({
  default: {
    toDataURL: vi.fn().mockResolvedValue('data:image/png;base64,MOCKQR'),
  },
}))

vi.mock('@/api/order', () => ({
  orderApi: {
    create: vi.fn(),
    status: vi.fn(),
    reveal: vi.fn(),
    mockConfirm: vi.fn(),
  },
}))

const sampleProduct = {
  id: 6,
  categoryId: 3,
  categoryCode: 'codex',
  categoryName: 'Codex',
  cardVariant: 'STANDARD' as const,
  title: 'Codex Pro 5x',
  tags: [],
  highlights: ['官方正品', '账号质保'],
  salesCount: 84,
  defaultSkuId: 6,
  price: 820,
  availableStock: 10,
  maxPerOrder: 5,
}

describe('BuyPayModal', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    HTMLDialogElement.prototype.showModal = vi.fn()
    HTMLDialogElement.prototype.close = vi.fn()
  })

  it('keeps authorize button disabled and QR locked until phone and consent are provided', async () => {
    const wrapper = mount(BuyPayModal, {
      props: {
        open: false,
        product: sampleProduct,
        skuId: 6,
        unitPrice: 820,
        quantity: 1,
      },
    })
    await wrapper.setProps({ open: true })
    expect(wrapper.text()).toContain('授权后查看收款码')
    const btn = wrapper.find('button[type="submit"]')
    expect(btn.attributes('disabled')).toBeDefined()

    await wrapper.find('#checkout-phone').setValue('13800138000')
    expect(btn.attributes('disabled')).toBeDefined()
    await wrapper.find('input[type="checkbox"]').setValue(true)
    expect(btn.attributes('disabled')).toBeUndefined()
  })

  it('renders QR code and fallback payment link for ShujiePAY jump url', async () => {
    vi.mocked(orderApi.create).mockResolvedValueOnce({
      code: 200,
      msg: 'ok',
      data: {
        orderNo: '261222000000000123',
        totalAmount: 820,
        status: 'PENDING_PAY',
        payCodeUrl: 'https://www.shujiepay.com/pay/alipay/demo123',
        payType: 'jump',
        expireTime: new Date(Date.now() + 900_000).toISOString(),
        pollToken: 'poll-abc',
        mockPayEnabled: false,
      },
    })

    const wrapper = mount(BuyPayModal, {
      props: {
        open: false,
        product: sampleProduct,
        skuId: 6,
        unitPrice: 820,
        quantity: 1,
      },
    })
    await wrapper.setProps({ open: true })
    await wrapper.find('#checkout-phone').setValue('13800138000')
    await wrapper.find('input[type="checkbox"]').setValue(true)
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(wrapper.text()).toContain('支付宝支付')

    const qrImg = wrapper.find('img.qr-canvas')
    expect(qrImg.exists()).toBe(true)
    expect(qrImg.attributes('src')).toBe('data:image/png;base64,MOCKQR')

    const jumpLink = wrapper.find('a.pay-jump-btn')
    expect(jumpLink.exists()).toBe(true)
    expect(jumpLink.attributes('href')).toBe('https://www.shujiepay.com/pay/alipay/demo123')
    expect(wrapper.find('button.mock-btn').exists()).toBe(false)
    wrapper.unmount()
  })
})
