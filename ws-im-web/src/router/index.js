import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  { path: '/login', name: 'login', component: () => import('@/views/Login.vue') },

  // 三个主模块（底部 Dock）
  { path: '/chats', name: 'chats', component: () => import('@/views/Chats.vue') },
  { path: '/contacts', name: 'contacts', component: () => import('@/views/Contacts.vue') },
  { path: '/mine', name: 'mine', component: () => import('@/views/Mine.vue') },

  // 选中某个会话：桌面端还是在同一个双栏页里，只是右栏换人
  { path: '/chat/:id', name: 'chat', component: () => import('@/views/Chats.vue') },

  { path: '/requests', name: 'requests', component: () => import('@/views/FriendRequests.vue') },
  { path: '/add', name: 'add', component: () => import('@/views/AddFriend.vue') },

  { path: '/', redirect: '/chats' },
  { path: '/:pathMatch(.*)*', redirect: '/chats' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const token = localStorage.getItem('im_token')
  if (to.path !== '/login' && !token) return '/login'
  if (to.path === '/login' && token) return '/chats'
  return true
})

export default router
