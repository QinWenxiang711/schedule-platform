import { createApp } from 'vue'
import { createPinia } from 'pinia'
import { createRouter, createWebHistory } from 'vue-router'
import App from './App.vue'
import Login from './views/Login.vue'
import Profile from './views/Profile.vue'
import CalendarView from './views/CalendarView.vue'
import DiscoverSchedules from './views/DiscoverSchedules.vue'
import AdminPanel from './views/AdminPanel.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'login',
      component: Login
    },
    {
      path: '/profile',
      name: 'Profile',
      component: Profile
    },
    {
      path: '/calendar',
      name: 'Calendar',
      component: CalendarView
    },
    {
      path: '/discover',
      name: 'Discover',
      component: DiscoverSchedules
    },
    {
      path: '/admin',
      name: 'Admin',
      component: AdminPanel
    }
  ]
})

// 添加路由守卫，确保进入Profile页面时刷新日程
router.beforeEach((to, from, next) => {
  if (to.path === '/profile' && from.path === '/calendar') {
    // 从Calendar返回Profile时，标记需要刷新
    sessionStorage.setItem('refreshProfile', 'true')
  }
  next()
})

const app = createApp(App)

app.use(createPinia())
app.use(router)

app.mount('#app')
