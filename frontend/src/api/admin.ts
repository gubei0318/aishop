import requestAdmin from '@/utils/requestAdmin'
import type { ApiResult, CaptchaVO } from '@/types'

export const adminApi = {
  captcha: () => requestAdmin.get('/public/captcha') as unknown as Promise<ApiResult<CaptchaVO>>,
  login: (data: { username: string; password: string; captchaId: string; captchaCode: string }) =>
    requestAdmin.post('/admin/auth/login', data) as unknown as Promise<ApiResult<{ token: string }>>,
  dashboard: (days = 7) => requestAdmin.get('/admin/dashboard/summary', { params: { days } }) as unknown as Promise<ApiResult<any>>,
  categories: () => requestAdmin.get('/admin/categories') as unknown as Promise<ApiResult<any[]>>,
  saveCategory: (data: any) => (data.id ? requestAdmin.put('/admin/categories', data) : requestAdmin.post('/admin/categories', data)) as unknown as Promise<ApiResult<any>>,
  products: () => requestAdmin.get('/admin/products') as unknown as Promise<ApiResult<any[]>>,
  saveProduct: (data: any) => (data.id ? requestAdmin.put('/admin/products', data) : requestAdmin.post('/admin/products', data)) as unknown as Promise<ApiResult<any>>,
  saveSku: (data: any) => (data.id ? requestAdmin.put('/admin/skus', data) : requestAdmin.post('/admin/skus', data)) as unknown as Promise<ApiResult<any>>,
  uploadMedia: (file: File) => {
    const fd = new FormData()
    fd.append('file', file)
    return requestAdmin.post('/admin/media/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } }) as unknown as Promise<ApiResult<{ url: string }>>
  },
  cards: (params: any) => requestAdmin.get('/admin/cards', { params }) as unknown as Promise<ApiResult<any>>,
  importCards: (data: { skuId: number; rawText: string }) => requestAdmin.post('/admin/cards/import', data) as unknown as Promise<ApiResult<{ importedCount: number; skippedDuplicateCount: number; failedCount: number }>>,
  invalidCard: (id: number) => requestAdmin.put(`/admin/cards/${id}/invalid`) as unknown as Promise<ApiResult<void>>,
  orders: (params: any) => requestAdmin.get('/admin/orders', { params }) as unknown as Promise<ApiResult<any>>,
  redeliver: (orderNo: string) => requestAdmin.post(`/admin/orders/${orderNo}/redeliver`) as unknown as Promise<ApiResult<void>>,
  refund: (orderNo: string, reason: string) => requestAdmin.post(`/admin/orders/${orderNo}/refund`, { reason }) as unknown as Promise<ApiResult<void>>,
  tasks: () => requestAdmin.get('/admin/tasks') as unknown as Promise<ApiResult<any[]>>,
  saveTask: (data: any) => (data.id ? requestAdmin.put('/admin/tasks', data) : requestAdmin.post('/admin/tasks', data)) as unknown as Promise<ApiResult<any>>,
  submissions: (auditStatus?: string) => requestAdmin.get('/admin/tasks/submissions', { params: { auditStatus } }) as unknown as Promise<ApiResult<any[]>>,
  auditSubmission: (id: number, data: { auditStatus: string; rejectReason?: string }) =>
    requestAdmin.put(`/admin/tasks/submissions/${id}/audit`, data) as unknown as Promise<ApiResult<void>>,
  payoutSubmission: (id: number, remark: string) =>
    requestAdmin.put(`/admin/tasks/submissions/${id}/payout`, { remark }) as unknown as Promise<ApiResult<void>>,
  siteConfig: () => requestAdmin.get('/admin/site-config') as unknown as Promise<ApiResult<any[]>>,
  saveSiteConfig: (configs: any[]) => requestAdmin.put('/admin/site-config', configs) as unknown as Promise<ApiResult<void>>,
  ticker: () => requestAdmin.get('/admin/ticker') as unknown as Promise<ApiResult<any[]>>,
  addTicker: (data: any) => requestAdmin.post('/admin/ticker', data) as unknown as Promise<ApiResult<any>>,
  delTicker: (id: number) => requestAdmin.delete(`/admin/ticker/${id}`) as unknown as Promise<ApiResult<void>>,
  sysUsers: () => requestAdmin.get('/admin/sys/users') as unknown as Promise<ApiResult<any[]>>,
  sysRoles: () => requestAdmin.get('/admin/sys/roles') as unknown as Promise<ApiResult<any[]>>,
  sysMenus: () => requestAdmin.get('/admin/sys/menus') as unknown as Promise<ApiResult<any[]>>,
  sysLogs: () => requestAdmin.get('/admin/sys/logs') as unknown as Promise<ApiResult<any[]>>,
}
