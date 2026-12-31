export const MINI_PROGRAM_TOKEN_KEY = 'yue-mini-token'
export const MINI_PROGRAM_TOKEN_EXPIRES_KEY = 'yue-mini-token-expires-at'
export const LOGIN_PAGE_URL = '/pages/login/login'
export const HOME_PAGE_URL = '/pages/home/home'

const POST_LOGIN_URL_KEY = 'yue-mini-post-login-url'
const LOGIN_ROUTE = 'pages/login/login'
const ROUTE_APIS = ['navigateTo', 'redirectTo', 'reLaunch', 'switchTab'] as const

let sessionValidated = false
let redirectingToLogin = false
let interceptorsInstalled = false

interface PageLike {
  route?: string
  options?: Record<string, unknown>
  $page?: { options?: Record<string, unknown> }
}

function routeOf(url: string) {
  return url.split('?')[0].replace(/^\/+/, '')
}

function isLoginUrl(url: string) {
  return routeOf(url) === LOGIN_ROUTE
}

function normalizeInternalUrl(url: string) {
  const trimmedUrl = url.trim()
  const path = routeOf(trimmedUrl)
  if (!path.startsWith('pages/') || path === LOGIN_ROUTE)
    return ''

  return `/${trimmedUrl.replace(/^\/+/, '')}`
}

export function getCurrentPageUrl() {
  const pages = getCurrentPages()
  const page = pages[pages.length - 1] as PageLike | undefined
  if (!page?.route)
    return ''

  const options = page.options || page.$page?.options || {}
  const query = Object.entries(options)
    .filter(([, value]) => value !== undefined && value !== null)
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`)
    .join('&')

  return `/${page.route}${query ? `?${query}` : ''}`
}

export function isLoginPage(url = getCurrentPageUrl()) {
  return Boolean(url) && isLoginUrl(url)
}

export function isAuthSessionValidated() {
  if (!sessionValidated || !uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY))
    return false

  const expiresAt = uni.getStorageSync(MINI_PROGRAM_TOKEN_EXPIRES_KEY) as string | undefined
  if (expiresAt) {
    const expiration = Date.parse(expiresAt)
    if (!Number.isFinite(expiration) || expiration <= Date.now()) {
      invalidateAuthSession()
      return false
    }
  }

  return true
}

export function markAuthSessionValidated() {
  if (uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY))
    sessionValidated = true
}

export function invalidateAuthSession() {
  sessionValidated = false
  uni.removeStorageSync(MINI_PROGRAM_TOKEN_KEY)
  uni.removeStorageSync(MINI_PROGRAM_TOKEN_EXPIRES_KEY)
}

export function rememberPostLoginUrl(url: string) {
  const internalUrl = normalizeInternalUrl(url)
  if (internalUrl)
    uni.setStorageSync(POST_LOGIN_URL_KEY, internalUrl)
}

export function clearPostLoginUrl() {
  uni.removeStorageSync(POST_LOGIN_URL_KEY)
}

export function consumePostLoginUrl() {
  const storedUrl = uni.getStorageSync(POST_LOGIN_URL_KEY) as string | undefined
  clearPostLoginUrl()
  return storedUrl ? normalizeInternalUrl(storedUrl) || HOME_PAGE_URL : HOME_PAGE_URL
}

export function requireLogin(targetUrl = getCurrentPageUrl()) {
  rememberPostLoginUrl(targetUrl)
  sessionValidated = false

  if (isLoginPage() || redirectingToLogin)
    return

  redirectingToLogin = true
  uni.reLaunch({
    url: LOGIN_PAGE_URL,
    complete: () => {
      redirectingToLogin = false
    },
  })
}

export function handleExpiredAuthSession(targetUrl = getCurrentPageUrl()) {
  invalidateAuthSession()
  if (isLoginPage()) {
    if (!redirectingToLogin) {
      redirectingToLogin = true
      uni.reLaunch({
        url: LOGIN_PAGE_URL,
        complete: () => {
          redirectingToLogin = false
        },
      })
    }
    return
  }

  requireLogin(targetUrl)
}

export function installAuthGuard() {
  if (interceptorsInstalled)
    return

  interceptorsInstalled = true
  ROUTE_APIS.forEach((apiName) => {
    uni.addInterceptor(apiName, {
      invoke(options) {
        const targetUrl = options?.url || ''
        if (!targetUrl || isLoginUrl(targetUrl))
          return true

        if (isAuthSessionValidated())
          return true

        requireLogin(targetUrl)
        return false
      },
    })
  })
}
