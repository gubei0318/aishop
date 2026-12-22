import requestMember from '@/utils/requestMember'
import type { ApiResult, CreateOrderVO, OrderLookupVO, OrderStatusVO, RevealVO, TaskItem } from '@/types'

export const orderApi = {
  create(data: { skuId: number; quantity: number; contactPhone: string; consentAccepted: boolean }, idempotencyKey?: string) {
    return requestMember.post('/orders', data, {
      headers: idempotencyKey ? { 'Idempotency-Key': idempotencyKey } : undefined,
    }) as unknown as Promise<ApiResult<CreateOrderVO>>
  },
  status(orderNo: string, pollToken?: string) {
    return requestMember.get(`/orders/${orderNo}/status`, { params: { pollToken } }) as unknown as Promise<ApiResult<OrderStatusVO>>
  },
  mockConfirm(orderNo: string) {
    return requestMember.post(`/pay/mock/confirm/${orderNo}`) as unknown as Promise<ApiResult<any>>
  },
  lookup(data: { phone: string; orderNo?: string; captchaId: string; captchaCode: string }) {
    return requestMember.post('/orders/lookup', data) as unknown as Promise<ApiResult<OrderLookupVO>>
  },
  reveal(orderNo: string, data: { lookupToken?: string; pollToken?: string }) {
    return requestMember.post(`/orders/${orderNo}/reveal`, data) as unknown as Promise<ApiResult<RevealVO>>
  },
  myOrders() {
    return requestMember.get('/orders/my') as unknown as Promise<ApiResult<any[]>>
  },
}

export const taskApi = {
  list() {
    return requestMember.get('/tasks') as unknown as Promise<ApiResult<{ activeCount: number; completedOrPaidCount: number; records: TaskItem[] }>>
  },
  uploadScreenshot(file: File) {
    const fd = new FormData()
    fd.append('file', file)
    return requestMember.post('/tasks/upload', fd, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }) as unknown as Promise<ApiResult<{ url: string }>>
  },
  submit(taskId: number, data: { screenshotUrl: string; payoutNote?: string }) {
    return requestMember.post(`/tasks/${taskId}/submissions`, data) as unknown as Promise<ApiResult<any>>
  },
}
