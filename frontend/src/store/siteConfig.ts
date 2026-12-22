import { defineStore } from 'pinia'
import { ref } from 'vue'
import requestMember from '@/utils/requestMember'
import type { ApiResult } from '@/types'

export const useSiteConfigStore = defineStore('siteConfig', () => {
  const config = ref<Record<string, string>>({
    site_title: 'AI小铺 - AI工具与上网服务，一站式购买',
    brand_name: 'AI小铺',
    qq_group_no: '3511278651',
    qq_group_qr_url: '/api/v1/public/assets/group-qr.svg',
    external_sms_url: 'https://codexbox.cn/',
    mobile_checkout_enabled: 'false',
    disclaimer_text: '本站商品为虚拟商品，购买即视为同意风险提示与免责声明。',
  })
  const loaded = ref(false)

  async function fetchConfig(force = false) {
    if (loaded.value && !force) return config.value
    try {
      const res = (await requestMember.get('/public/site-config')) as unknown as ApiResult<Record<string, string>>
      if (res.code === 200 && res.data) {
        config.value = { ...config.value, ...res.data }
        if (config.value.site_title) document.title = config.value.site_title
        loaded.value = true
      }
    } catch {
      // keep defaults
    }
    return config.value
  }

  return { config, fetchConfig }
})
