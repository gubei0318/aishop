import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import SafeImage from '../SafeImage.vue'

describe('SafeImage', () => {
  it('falls back to local placeholder on load error without looping', async () => {
    const wrapper = mount(SafeImage, {
      props: { src: 'https://broken.example/img.png', alt: 'broken' },
    })
    const img = wrapper.find('img')
    expect(img.attributes('src')).toBe('https://broken.example/img.png')
    await img.trigger('error')
    expect(img.attributes('src')).toBe('/images/product-placeholder.svg')
  })

  it('appends cache-busting version query to same-origin public assets only', () => {
    const localWrapper = mount(SafeImage, {
      props: { src: '/api/v1/public/assets/icons/chatgpt.svg', alt: 'ChatGPT' },
    })
    expect(localWrapper.find('img').attributes('src')).toBe('/api/v1/public/assets/icons/chatgpt.svg?v=20261222')

    const extWrapper = mount(SafeImage, {
      props: { src: 'https://cdn.example.com/logo.png', alt: 'External' },
    })
    expect(extWrapper.find('img').attributes('src')).toBe('https://cdn.example.com/logo.png')
  })
})
