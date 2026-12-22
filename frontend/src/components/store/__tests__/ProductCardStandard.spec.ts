import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ProductCardStandard from '../ProductCardStandard.vue'

const baseProduct = {
  id: 6,
  categoryId: 3,
  categoryCode: 'codex',
  categoryName: 'Codex',
  cardVariant: 'STANDARD' as const,
  title: 'Codex Pro 5x',
  subtitle: '官方直冲',
  iconUrl: '/api/v1/public/assets/icons/codex.svg',
  badgeText: '推荐',
  tags: [{ label: '官方直冲', color: 'blue' }],
  highlights: ['官方正品', '账号质保', '自动发货', '售后支持'],
  salesCount: 84,
  defaultSkuId: 6,
  price: 100,
  availableStock: 5,
  maxPerOrder: 5,
}

describe('ProductCardStandard', () => {
  it('updates total dynamically when quantity increments', async () => {
    const wrapper = mount(ProductCardStandard, {
      props: { product: baseProduct },
      global: { stubs: { 'router-link': { template: '<a><slot /></a>' } } },
    })
    expect(wrapper.text()).toContain('¥100.00')
    await wrapper.find('button[aria-label="增加数量"]').trigger('click')
    expect(wrapper.text()).toContain('¥200.00')
  })

  it('disables purchase button when stock is zero', () => {
    const wrapper = mount(ProductCardStandard, {
      props: { product: { ...baseProduct, availableStock: 0 } },
      global: { stubs: { 'router-link': { template: '<a><slot /></a>' } } },
    })
    expect(wrapper.find('.buy-btn').attributes('disabled')).toBeDefined()
    expect(wrapper.find('.buy-btn').text()).toBe('已售罄')
  })

  it('applies official brand theme class and label per product brand', () => {
    const cases = [
      { categoryCode: 'chatgpt', iconUrl: '/api/v1/public/assets/icons/chatgpt.svg', title: 'ChatGPT Plus', cls: 'brand-chatgpt', label: 'OpenAI' },
      { categoryCode: 'claude', iconUrl: '/api/v1/public/assets/icons/claude.svg', title: 'Claude Pro', cls: 'brand-claude', label: 'Anthropic' },
      { categoryCode: 'cursor', iconUrl: '/api/v1/public/assets/icons/cursor.svg', title: 'Cursor Premium', cls: 'brand-cursor', label: 'Cursor' },
      { categoryCode: 'gemini', iconUrl: '/api/v1/public/assets/icons/gemini.svg', title: 'Gemini Advanced', cls: 'brand-gemini', label: 'Google Gemini' },
    ]
    for (const c of cases) {
      const wrapper = mount(ProductCardStandard, {
        props: { product: { ...baseProduct, categoryCode: c.categoryCode, iconUrl: c.iconUrl, title: c.title } },
        global: { stubs: { 'router-link': { template: '<a><slot /></a>' } } },
      })
      expect(wrapper.classes()).toContain(c.cls)
      expect(wrapper.find('.brand-eyebrow').text()).toBe(c.label)
    }
  })
})
