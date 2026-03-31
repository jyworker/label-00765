import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    component: () => import('@/views/Layout.vue'),
    redirect: '/import',
    children: [
      {
        path: 'import',
        name: 'Import',
        component: () => import('@/views/ImportView.vue'),
        meta: { title: '数据导入', icon: 'Upload' },
      },
      {
        path: 'tasks',
        name: 'Tasks',
        component: () => import('@/views/TasksView.vue'),
        meta: { title: '任务管理', icon: 'List' },
      },
      {
        path: 'connections',
        name: 'Connections',
        component: () => import('@/views/ConnectionsView.vue'),
        meta: { title: '连接管理', icon: 'Connection' },
      },
      {
        path: 'logs',
        name: 'Logs',
        component: () => import('@/views/LogsView.vue'),
        meta: { title: '操作日志', icon: 'Document' },
      },
    ],
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
