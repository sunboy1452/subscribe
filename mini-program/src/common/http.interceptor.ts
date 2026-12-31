import type { RequestConfig, RequestInterceptor, RequestMeta, RequestOptions } from 'uview-pro'
import {
  getCurrentPageUrl,
  handleExpiredAuthSession,
  isLoginPage,
  MINI_PROGRAM_TOKEN_KEY,
} from '@/common/auth-guard'

const configuredApiBaseUrl = (import.meta as any).env?.VITE_API_BASE_URL as string | undefined
export const apiBaseUrl = (configuredApiBaseUrl || 'http://localhost:8080').replace(/\/$/, '')

// 全局配置
const httpRequestConfig: RequestConfig = {
  baseUrl: apiBaseUrl,
  header: {
    'content-type': 'application/json',
  },
  timeout: 50000,
  meta: {
    originalData: true,
    toast: true,
    loading: false,
  },
}

// 请求/响应拦截器
const httpInterceptor: RequestInterceptor = {
  // 请求拦截器
  request: (config: RequestOptions) => {
    const meta: RequestMeta = config.meta || {}
    meta.loading && showLoading()
    const token = uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY) as string
    if (token) {
      config.header = config.header || {}
      config.header.Authorization = `Bearer ${token}`
    }
    return config
  },
  // 响应拦截器
  response: async (response: any) => {
    const meta: RequestMeta = response.config?.meta || {}
    meta.loading && hideLoading()
    const { statusCode, data: rawData, errMsg } = response as any
    // 网络错误
    if (errMsg && errMsg.includes('Failed to connect')) {
      meta.toast && showToast('网络错误', 'error')
      throw new Error('网络错误')
    }
    if (errMsg && errMsg.includes('request:fail')) {
      meta.toast && showToast('请求错误：未知', 'error')
      throw new Error('请求错误：未知')
    }
    // 请求错误
    if (!(statusCode >= 200 && statusCode < 300)) {
      const apiMessage = (rawData as any)?.error?.message
      const apiCode = (rawData as any)?.error?.code
      if (statusCode === 401 && apiCode === 'UNAUTHORIZED') {
        const currentUrl = getCurrentPageUrl()
        handleExpiredAuthSession(currentUrl)
        if (meta.toast && !isLoginPage(currentUrl))
          showToast('登录状态已失效，请重新登录。', 'none')
        throw new Error(apiMessage || '登录状态已失效，请重新登录。')
      }

      const errorMessage = apiMessage || `请求错误[${statusCode}]`
      meta.toast && showToast(errorMessage, 'error')
      throw new Error(`${errorMessage}：${errMsg}`)
    }
    return rawData
  },
}

// 显示加载中，可以替换为uview-pro的u-loading-popup组件
function showLoading() {
  uni.showLoading({
    title: '加载中...',
    mask: true,
  })
}

// 隐藏加载中，可以替换为uview-pro的u-loading-popup组件
function hideLoading() {
  // 代码示例使用settimeout，仅为演示，实际开发中去掉
  setTimeout(() => {
    uni.hideLoading()
  }, 1000)
}

// 显示toast，可以替换为uview-pro的u-toast组件
function showToast(
  title = '',
  icon: 'success' | 'error' | 'none' = 'none',
  options: { duration: number } = { duration: 2000 },
) {
  if (title.length === 0) {
    return
  }
  // 代码示例使用settimeout，仅为演示，实际开发中去掉
  setTimeout(() => {
    uni.showToast({
      title,
      icon: title.length && title.length > 7 ? 'none' : icon,
      duration: options.duration || 2000,
    })
  }, 1000)
}

// 导出
export { httpInterceptor, httpRequestConfig }
