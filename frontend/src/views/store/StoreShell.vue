<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useSiteConfigStore } from '@/store/siteConfig'
import { useMemberStore } from '@/store/member'
import { useDesktopPurchaseHint } from '@/composables/useDesktopPurchaseHint'
import type { ProductCardItem, SkuVO } from '@/types'
import StoreHeader from '@/components/store/StoreHeader.vue'
import StoreFooter from '@/components/store/StoreFooter.vue'
import GroupQrModal from '@/components/store/GroupQrModal.vue'
import DesktopPurchaseHint from '@/components/store/DesktopPurchaseHint.vue'
import BuyPayModal from '@/components/store/BuyPayModal.vue'
import OrderLookupModal from '@/components/store/OrderLookupModal.vue'

const siteConfig = useSiteConfigStore()
const memberStore = useMemberStore()
const { showHint, guardPurchase } = useDesktopPurchaseHint()

const buyOpen = ref(false)
const buyProduct = ref<ProductCardItem | null>(null)
const buySkuId = ref<number | null>(null)
const buySkuName = ref('')
const buyUnitPrice = ref(0)
const buyQty = ref(1)

const lookupOpen = ref(false)
const lookupPhone = ref('')

function handleBuy(product: ProductCardItem, qty: number, sku?: SkuVO) {
  guardPurchase(() => {
    buyProduct.value = product
    buySkuId.value = sku?.id ?? product.defaultSkuId
    buySkuName.value = sku?.skuName ?? ''
    buyUnitPrice.value = Number(sku?.price ?? product.price)
    buyQty.value = qty
    buyOpen.value = true
  })
}

function handleLookup(phone: string) {
  lookupPhone.value = phone
  lookupOpen.value = true
}

onMounted(async () => {
  await siteConfig.fetchConfig()
  if (memberStore.isLoggedIn) await memberStore.fetchInfo()
})
</script>

<template>
  <div class="store-shell">
    <StoreHeader @lookup="handleLookup" />
    <main>
      <router-view @buy="handleBuy" />
    </main>
    <StoreFooter />
    <GroupQrModal />
    <DesktopPurchaseHint :open="showHint" @close="showHint = false" />
    <BuyPayModal
      :open="buyOpen"
      :product="buyProduct"
      :sku-id="buySkuId"
      :sku-name="buySkuName"
      :unit-price="buyUnitPrice"
      :quantity="buyQty"
      @close="buyOpen = false"
    />
    <OrderLookupModal :open="lookupOpen" :initial-phone="lookupPhone" @close="lookupOpen = false" />
  </div>
</template>

<style scoped>
.store-shell {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
}
main {
  flex: 1;
}
</style>
