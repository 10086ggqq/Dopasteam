import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { vHScroll } from './directives/hScroll'
import './styles/steam.css'

const app = createApp(App)
app.use(createPinia()).use(router)
app.directive('h-scroll', vHScroll)
app.mount('#app')
