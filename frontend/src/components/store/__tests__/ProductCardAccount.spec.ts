import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ProductCardAccount from '../ProductCardAccount.vue'

describe('ProductCardAccount', () => {
  it('renders masked account card without stepper or plaintext credentials', () => {
    const wrapper = mount(ProductCardAccount, {
      props: {
        product: {
          id: 18,
          categoryId: 9,
          categoryCode: 'apple-id',
          categoryName: 'Apple ID账号',
          cardVariant: 'ACCOUNT_MASKED',
          title: 'Apple ID 美国区',
          region: '美国',
          tags: [],
          highlights: [],
          salesCount: 219,
          defaultSkuId: 19,
          price: 29.9,
          availableStock: 10,
          maxPerOrder: 5,
        },
      },
    })
    expect(wrapper.classes()).toContain('brand-apple')
    expect(wrapper.find('.flag-wrap svg').exists()).toBe(true)
    expect(wrapper.text()).toContain('账号信息')
    expect(wrapper.text()).toContain('美国')
    expect(wrapper.text()).toContain('••••••••')
    expect(wrapper.find('input').exists()).toBe(false)
  })
})
