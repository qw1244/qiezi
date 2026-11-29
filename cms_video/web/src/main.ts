import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/main.scss'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })

const tg = (window as any).Telegram?.WebApp

if (tg && tg.initData && !localStorage.getItem('user_token')) {
  tg.ready()
  tg.expand()

  fetch('/api/auth/telegram', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ initData: tg.initData })
  })
    .then((res) => res.json())
    .then((data) => {
      if (data?.code === 0 && data?.data?.token) {
        localStorage.setItem('user_token', data.data.token)
        location.reload()
      } else {
        console.error('Telegram 登录失败：', data?.msg)
      }
    })
    .catch((err) => console.error('Telegram 登录失败：', err))
}

app.mount('#app')
