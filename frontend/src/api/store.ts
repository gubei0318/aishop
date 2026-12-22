import requestMember from '@/utils/requestMember'
import type { ApiResult, CaptchaVO, CategoryItem, PageResult, ProductCardItem, ProductDetail, TickerItem } from '@/types'

export const storeApi = {
  categories(groupType?: string) {
    return requestMember.get('/public/categories', { params: { groupType } }) as unknown as Promise<ApiResult<CategoryItem[]>>
  },
  products(params: { categoryCode?: string; groupType?: string; billingCycle?: string; pageNum?: number; pageSize?: number }) {
    return requestMember.get('/public/products', { params }) as unknown as Promise<ApiResult<PageResult<ProductCardItem>>>
  },
  productDetail(id: number) {
    return requestMember.get(`/public/products/${id}`) as unknown as Promise<ApiResult<ProductDetail>>
  },
  ticker() {
    return requestMember.get('/public/ticker') as unknown as Promise<ApiResult<TickerItem[]>>
  },
  captcha() {
    return requestMember.get('/public/captcha') as unknown as Promise<ApiResult<CaptchaVO>>
  },
  login(data: { username: string; password: string; captchaId: string; captchaCode: string }) {
    return requestMember.post('/auth/login', data) as unknown as Promise<ApiResult<{ token: string; user: { id: number; username: string } }>>
  },
  register(data: { username: string; password: string; captchaId: string; captchaCode: string }) {
    return requestMember.post('/auth/register', data) as unknown as Promise<ApiResult<{ token: string; user: { id: number; username: string } }>>
  },
}
