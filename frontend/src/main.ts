import { createApp } from 'vue'
import { createPinia } from 'pinia'
import '@fontsource-variable/nunito'
import 'element-plus/es/components/message-box/style/index'
import 'element-plus/es/components/notification/style/index'
import App from './App.vue'
import { router } from './router'
import { handleUnauthorized } from './session'
import { setUnauthorizedHandler } from './utils/http'
import './styles/index.scss'

const app = createApp(App)
app.use(createPinia())
app.use(router)

setUnauthorizedHandler(handleUnauthorized)

app.mount('#app')
