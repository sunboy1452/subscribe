import * as Pinia from 'pinia'
import uViewPro, { httpPlugin } from 'uview-pro'
import { createSSRApp } from 'vue'
import { installAuthGuard } from '@/common/auth-guard'
import themes from '@/common/uview-pro.theme'
import { enUS, zhCN } from '@/locale'
import store from '@/stores'
import App from './App.vue'
import { httpInterceptor, httpRequestConfig } from './common/http.interceptor'
import 'uno.css'

export function createApp() {
  installAuthGuard()
  const app = createSSRApp(App)
  app.use(uViewPro, {
    theme: {
      themes,
      defaultTheme: 'orange',
      defaultDarkMode: 'light',
    },
    locale: {
      locales: [zhCN, enUS],
      defaultLocale: 'zh-CN',
    },
  })
  app.use(httpPlugin, {
    requestConfig: httpRequestConfig,
    interceptor: httpInterceptor,
  })
  app.use(store)
  return {
    app,
    Pinia,
  }
}
