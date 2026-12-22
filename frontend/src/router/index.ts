import { createRouter, createWebHistory } from 'vue-router'
import { getAdminToken } from '@/utils/requestAdmin'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      component: () => import('@/views/store/StoreShell.vue'),
      children: [
        { path: '', name: 'Home', component: () => import('@/views/store/HomeView.vue') },
        { path: 'ai-tools', name: 'AiTools', component: () => import('@/views/store/AiToolsView.vue') },
        { path: 'network', name: 'Network', component: () => import('@/views/store/NetworkView.vue') },
        { path: 'task-hall', name: 'TaskHall', component: () => import('@/views/store/TaskHallView.vue') },
        { path: 'products/:id', name: 'ProductDetail', component: () => import('@/views/store/ProductDetailView.vue') },
        { path: 'login', name: 'Login', component: () => import('@/views/store/LoginView.vue') },
        { path: 'register', name: 'Register', component: () => import('@/views/store/RegisterView.vue') },
      ],
    },
    {
      path: '/admin/login',
      name: 'AdminLogin',
      component: () => import('@/views/admin/AdminLoginView.vue'),
    },
    {
      path: '/admin',
      component: () => import('@/views/admin/AdminLayout.vue'),
      redirect: '/admin/dashboard',
      meta: { requiresAdmin: true },
      children: [
        { path: 'dashboard', name: 'AdminDashboard', component: () => import('@/views/admin/DashboardView.vue') },
        { path: 'catalog', name: 'AdminCatalog', component: () => import('@/views/admin/CatalogManageView.vue') },
        { path: 'cards', name: 'AdminCards', component: () => import('@/views/admin/CardInventoryView.vue') },
        { path: 'orders', name: 'AdminOrders', component: () => import('@/views/admin/OrderManageView.vue') },
        { path: 'tasks', name: 'AdminTasks', component: () => import('@/views/admin/TaskAuditView.vue') },
        { path: 'config', name: 'AdminConfig', component: () => import('@/views/admin/SiteConfigView.vue') },
        { path: 'system', name: 'AdminSystem', component: () => import('@/views/admin/SystemRbacView.vue') },
      ],
    },
  ],
})

router.beforeEach((to) => {
  if (to.matched.some((r) => r.meta.requiresAdmin) && !getAdminToken()) {
    return { path: '/admin/login' }
  }
  return true
})

export default router
