export interface ApiResult<T> {
  code: number
  msg: string
  data: T
}

export interface PageResult<T> {
  records: T[]
  total: number
  pageNum: number
  pageSize: number
}

export interface CategoryItem {
  id: number
  code: string
  name: string
  groupType: 'AI_TOOL' | 'NETWORK' | 'ACCOUNT'
  iconUrl: string
  sortOrder: number
  status: number
}

export interface TagVO {
  label: string
  color: 'green' | 'blue' | 'orange' | string
}

export interface TutorialStepVO {
  step: string
  title: string
  desc: string
}

export interface SkuVO {
  id: number
  skuName: string
  billingCycle: string
  price: number
  maxPerOrder: number
  isDefault: boolean
  availableStock: number
}

export type CardVariant = 'STANDARD' | 'ACCOUNT_MASKED'

export interface ProductCardItem {
  id: number
  categoryId: number
  categoryCode: string
  categoryName: string
  cardVariant: CardVariant
  title: string
  subtitle?: string
  iconUrl?: string
  region?: string
  badgeText?: string
  tags: TagVO[]
  highlights: string[]
  salesCount: number
  defaultSkuId: number
  price: number
  availableStock: number
  maxPerOrder: number
  billingCycle?: string
}

export interface ProductDetail {
  id: number
  groupType: string
  categoryCode: string
  categoryName: string
  cardVariant: CardVariant
  title: string
  subtitle?: string
  iconUrl?: string
  region?: string
  badgeText?: string
  tags: TagVO[]
  highlights: string[]
  description: string
  notice: string
  tutorial: TutorialStepVO[]
  salesCount: number
  skus: SkuVO[]
}

export interface TickerItem {
  id: number
  maskedBuyer: string
  actionText: string
  productName: string
  detailTag: string
}

export interface CaptchaVO {
  captchaId: string
  imageBase64: string
  expiresIn: number
}

export interface CreateOrderVO {
  orderNo: string
  totalAmount: number
  status: string
  payCodeUrl: string
  payType?: string
  expireTime: string
  pollToken: string
  mockPayEnabled: boolean
}

export interface OrderStatusVO {
  orderNo: string
  status: string
  totalAmount: number
  productTitle: string
  skuName: string
  quantity: number
  expireTime: string
  maskedCards: string[]
}

export interface OrderLookupItem {
  orderNo: string
  productTitle: string
  skuName: string
  quantity: number
  totalAmount: number
  status: string
  maskedPhone: string
  maskedCards: string[]
  createTime: string
}

export interface OrderLookupVO {
  lookupToken: string
  records: OrderLookupItem[]
}

export interface RevealVO {
  orderNo: string
  productTitle: string
  skuName: string
  cards: string[]
}

export interface TaskItem {
  id: number
  title: string
  description: string
  rewardAmount: number
  quota: number
  approvedCount: number
  endTime?: string
  mySubmission?: {
    id: number
    auditStatus: string
    rejectReason: string
    payoutStatus: string
  } | null
}
