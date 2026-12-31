<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { useMiniProgramAuthApi } from '@/api/useMiniProgramAuthApi'
import {
  consumePostLoginUrl,
  MINI_PROGRAM_TOKEN_KEY,
} from '@/common/auth-guard'
import { useUserStore } from '@/stores/user'

const phoneMode = ref(false)
const phone = ref('')
const code = ref('')
const agreed = ref(false)
const wechatLoading = ref(false)
const sessionChecking = ref(false)
const miniProgramAuthApi = useMiniProgramAuthApi()
const userStore = useUserStore()
let restoringSession: Promise<void> | null = null

function showToast(title: string) {
  uni.showToast({ title, icon: 'none' })
}

function onPrivacyAgree() {
  agreed.value = true
}

function openPhoneLogin() {
  phoneMode.value = true
}

function backToMethods() {
  phoneMode.value = false
}

function getWechatCode() {
  return new Promise<string>((resolve, reject) => {
    // #ifdef MP-WEIXIN
    uni.login({
      provider: 'weixin',
      success: (result) => {
        if (result.code) {
          resolve(result.code)
        }
        else {
          reject(new Error('微信授权失败，请重试'))
        }
      },
      fail: () => reject(new Error('微信授权失败，请重试')),
    })
    // #endif

    // #ifndef MP-WEIXIN
    reject(new Error('请在微信小程序中使用快捷登录'))
    // #endif
  })
}

function enterSystem() {
  uni.reLaunch({ url: consumePostLoginUrl() })
}

async function restoreStoredSession() {
  const token = uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY) as string
  if (!token) {
    if (userStore.accessToken || userStore.isLoggedIn)
      userStore.logout()
    return
  }

  try {
    const currentUser = await miniProgramAuthApi.currentUser()
    userStore.setCurrentUser(currentUser)
    enterSystem()
  }
  catch (error) {
    if (!uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY)) {
      userStore.logout()
      showToast(error instanceof Error ? error.message : '登录状态已失效，请重新登录')
      return
    }

    showToast('暂时无法验证登录状态，请检查网络后重试')
  }
}

onShow(() => {
  if (restoringSession)
    return

  sessionChecking.value = true
  restoringSession = restoreStoredSession().finally(() => {
    sessionChecking.value = false
    restoringSession = null
  })
})

async function continueWithWechat() {
  if (!agreed.value) {
    showToast('请先阅读并同意用户协议和隐私政策')
    return
  }

  if (wechatLoading.value || sessionChecking.value) {
    return
  }
  wechatLoading.value = true
  let sessionSaved = false

  try {
    const wxCode = await getWechatCode()
    const session = await miniProgramAuthApi.loginWithWechat(wxCode)
    userStore.saveAccessToken(session.token, session.expiresAt)
    sessionSaved = true

    const currentUser = await miniProgramAuthApi.currentUser()
    userStore.setCurrentUser(currentUser)
    uni.showToast({ title: '登录成功', icon: 'success' })
    setTimeout(() => {
      enterSystem()
    }, 350)
  }
  catch (error) {
    if (sessionSaved) {
      userStore.logout()
      showToast(error instanceof Error ? error.message : '登录后验证失败，请重试')
    }
    else {
      showToast(error instanceof Error ? error.message : '微信快捷登录失败，请重试')
    }
  }
  finally {
    wechatLoading.value = false
  }
}

function requestCode() {
  if (!/^1\d{10}$/.test(phone.value)) {
    showToast('请输入正确的手机号')
    return
  }
  if (!agreed.value) {
    showToast('请先阅读并同意用户协议和隐私政策')
    return
  }

  showToast('短信验证码服务尚未接入')
}

function submitPhoneLogin() {
  if (!/^1\d{10}$/.test(phone.value)) {
    showToast('请输入正确的手机号')
    return
  }
  if (!/^\d{6}$/.test(code.value)) {
    showToast('请输入6位验证码')
    return
  }
  if (!agreed.value) {
    showToast('请先阅读并同意用户协议和隐私政策')
    return
  }

  showToast('手机号登录服务尚未接入')
}

function openDocument(name: string) {
  uni.showModal({
    title: name,
    content: `${name}页面暂未配置。`,
    showCancel: false,
    confirmColor: '#c94a13',
  })
}

function contactSupport() {
  uni.showModal({
    title: '联系食堂服务台',
    content: '请联系园区食堂服务台获取帮助。',
    showCancel: false,
    confirmColor: '#c94a13',
  })
}
</script>

<template>
  <view class="login-page">
    <scroll-view class="login-scroll" scroll-y :show-scrollbar="false">
      <view class="brand-area">
        <u-status-bar background="transparent" />
        <image class="brand-logo" src="/static/yue-service-logo.png" mode="widthFix" />
        <view class="brand-copy">
          <text class="brand-line brand-line-dark">好好吃饭，</text>
          <text class="brand-line brand-line-orange">从这里开始</text>
        </view>
        <image class="soup-art" src="/static/login/img-418d605b.svg" mode="aspectFit" />
      </view>

      <view class="auth-panel">
        <template v-if="!phoneMode">
          <view class="auth-heading">
            <text class="panel-title">登录悦管家</text>
            <text class="panel-subtitle">登录后即可点餐、预约和查看订单</text>
          </view>

          <view class="auth-actions">
            <button class="auth-button wechat-button" :class="{ 'wechat-button-loading': wechatLoading || sessionChecking }" :disabled="!agreed || wechatLoading || sessionChecking" hover-class="button-hover" @click="continueWithWechat">
              <image class="button-icon wechat-icon" src="/static/login/img-bacd6e85.svg" mode="aspectFit" />
              <text>{{ sessionChecking ? '正在验证登录…' : wechatLoading ? '正在登录…' : '微信一键登录' }}</text>
            </button>
            <button class="auth-button phone-button" :disabled="sessionChecking" hover-class="button-hover" @click="openPhoneLogin">
              <image class="button-icon phone-icon" src="/static/login/img-55d70c0c.svg" mode="aspectFit" />
              <text>手机号登录</text>
            </button>
          </view>

          <view class="consent-row">
            <button class="consent-check" :class="{ 'consent-checked': agreed }" open-type="agreePrivacyAuthorization" role="checkbox" :aria-checked="agreed" aria-label="同意用户协议和隐私政策" @agreeprivacyauthorization="onPrivacyAgree">
              <text v-if="agreed" class="check-mark">✓</text>
            </button>
            <view class="consent-copy">
              <text>我已阅读并同意</text>
              <text class="consent-link" @click.stop="openDocument('用户协议')">《用户协议》</text>
              <text>和</text>
              <text class="consent-link" @click.stop="openDocument('隐私政策')">《隐私政策》</text>
            </view>
          </view>
          <text v-if="!agreed" class="consent-hint">请勾选协议后使用微信快捷登录</text>
        </template>

        <template v-else>
          <view class="auth-heading phone-heading">
            <text class="panel-title">手机号登录</text>
            <text class="panel-subtitle">使用验证码安全登录悦管家</text>
          </view>

          <view class="phone-form">
            <view class="input-row">
              <text class="input-prefix">+86</text>
              <input v-model="phone" class="auth-input" type="number" :maxlength="11" placeholder="请输入手机号" placeholder-class="input-placeholder" />
            </view>
            <view class="input-row code-row">
              <input v-model="code" class="auth-input" type="number" :maxlength="6" placeholder="请输入验证码" placeholder-class="input-placeholder" />
              <button class="get-code-button" hover-class="button-hover" @click="requestCode">获取验证码</button>
            </view>
            <button class="auth-button wechat-button phone-submit" hover-class="button-hover" @click="submitPhoneLogin">手机号验证码登录</button>
            <button class="back-method-button" hover-class="link-hover" @click="backToMethods">返回其他登录方式</button>
          </view>

          <view class="consent-row phone-consent">
            <button class="consent-check" :class="{ 'consent-checked': agreed }" open-type="agreePrivacyAuthorization" role="checkbox" :aria-checked="agreed" aria-label="同意用户协议和隐私政策" @agreeprivacyauthorization="onPrivacyAgree">
              <text v-if="agreed" class="check-mark">✓</text>
            </button>
            <view class="consent-copy">
              <text>我已阅读并同意</text>
              <text class="consent-link" @click.stop="openDocument('用户协议')">《用户协议》</text>
              <text>和</text>
              <text class="consent-link" @click.stop="openDocument('隐私政策')">《隐私政策》</text>
            </view>
          </view>
        </template>

        <view class="support-link" role="button" aria-label="联系食堂服务台" @click="contactSupport">
          <image class="support-icon" src="/static/login/img-996b1319.svg" mode="aspectFit" />
          <text>联系食堂服务台</text>
        </view>
      </view>
    </scroll-view>

  </view>
</template>

<style lang="scss" scoped>
.login-page {
  --login-ink: #39251e;
  --login-brand: #b5491c;
  --login-muted: #927e70;
  --login-line: #eddac6;
  --login-cream: #fffaf3;
  --login-orange-start: #da5415;
  --login-orange-end: #c9420b;
  min-height: 100vh;
  background: #fff;
  color: var(--login-ink);
  font-family: -apple-system, BlinkMacSystemFont, "PingFang SC", "Microsoft YaHei", sans-serif;
}

.login-scroll {
  width: 100%;
  height: 100vh;
}

.brand-area {
  position: relative;
  height: 708rpx;
  overflow: hidden;
  background: linear-gradient(180deg, #fffdf6 0%, #fff2d1 38%, #ffd071 100%);
}

.brand-logo {
  position: absolute;
  z-index: 1;
  top: 194rpx;
  left: 50rpx;
  width: 220rpx;
}

.brand-copy {
  position: absolute;
  z-index: 2;
  top: 338rpx;
  left: 50rpx;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.brand-line {
  font-size: 50rpx;
  font-weight: 700;
  line-height: 1.42;
  letter-spacing: 0;
}

.brand-line-dark { color: var(--login-ink); }
.brand-line-orange { color: var(--login-brand); }

.soup-art {
  position: absolute;
  top: 222rpx;
  left: 268rpx;
  width: 462rpx;
  height: 375rpx;
}

.auth-panel {
  position: relative;
  z-index: 3;
  min-height: calc(100vh - 612rpx);
  margin-top: -96rpx;
  padding: 88rpx 0 calc(50rpx + env(safe-area-inset-bottom));
  border-radius: 64rpx 64rpx 0 0;
  background: #fff;
}

.auth-heading {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.panel-title {
  color: var(--login-ink);
  font-size: 50rpx;
  font-weight: 700;
  line-height: 60rpx;
}

.panel-subtitle {
  margin-top: 34rpx;
  color: var(--login-muted);
  font-size: 27rpx;
  line-height: 34rpx;
}

.auth-actions {
  display: flex;
  flex-direction: column;
  gap: 31rpx;
  margin: 76rpx 54rpx 0;
}

.auth-button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 108rpx;
  padding: 0 24rpx;
  border-radius: 36rpx;
  font-size: 32rpx;
  font-weight: 600;
  line-height: 1;
}

.wechat-button {
  color: #fff;
  background: linear-gradient(105deg, var(--login-orange-start), var(--login-orange-end));
  box-shadow: 0 14rpx 26rpx rgba(197, 69, 16, 0.2);
}

.wechat-button-loading { opacity: 0.75; }

.phone-button {
  color: var(--login-ink);
  border: 2rpx solid var(--login-line);
  background: var(--login-cream);
}

.button-icon { flex: none; margin-right: 16rpx; }
.wechat-icon { width: 50rpx; height: 50rpx; }
.phone-icon { width: 44rpx; height: 44rpx; }
.button-hover { opacity: 0.84; }

.consent-row {
  display: flex;
  align-items: center;
  min-height: 85rpx;
  margin: 26rpx 44rpx 0;
}

.consent-hint {
  display: block;
  margin: 0 94rpx;
  color: #a99482;
  font-size: 22rpx;
  line-height: 30rpx;
}

.consent-check {
  display: flex;
  flex: none;
  align-items: center;
  justify-content: center;
  width: 36rpx;
  height: 36rpx;
  padding: 0;
  margin-right: 14rpx;
  border: 2rpx solid #d9c5b0;
  border-radius: 50%;
  background: #fff;
  line-height: 1;
}

.consent-check::after { border: 0; }

.consent-checked {
  border-color: var(--login-brand);
  background: var(--login-brand);
}

.check-mark { color: #fff; font-size: 24rpx; line-height: 1; }
.consent-copy { display: flex; flex-wrap: wrap; align-items: center; color: var(--login-muted); font-size: 24rpx; line-height: 1.7; }
.consent-link { color: var(--login-brand); }

.support-link {
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 108rpx;
  color: var(--login-muted);
  font-size: 28rpx;
  line-height: 36rpx;
}

.support-icon { width: 36rpx; height: 36rpx; margin-right: 12rpx; }

.phone-heading { margin-bottom: 56rpx; }

.phone-form {
  display: flex;
  flex-direction: column;
  gap: 24rpx;
  margin: 0 54rpx;
}

.input-row {
  display: flex;
  align-items: center;
  width: 100%;
  height: 100rpx;
  padding: 0 28rpx;
  border: 2rpx solid var(--login-line);
  border-radius: 24rpx;
  background: var(--login-cream);
}

.input-prefix {
  flex: none;
  margin-right: 20rpx;
  color: var(--login-ink);
  font-size: 30rpx;
}

.auth-input {
  flex: 1;
  min-width: 0;
  height: 100%;
  color: var(--login-ink);
  font-size: 30rpx;
}

.input-placeholder { color: #ae9c8d; }
.code-row { padding-right: 16rpx; }

.get-code-button {
  flex: none;
  padding: 14rpx 12rpx;
  color: var(--login-brand);
  font-size: 24rpx;
  line-height: 1.2;
}

.phone-submit { margin-top: 12rpx; }

.back-method-button {
  align-self: center;
  padding: 16rpx 24rpx;
  color: var(--login-brand);
  font-size: 26rpx;
  line-height: 1.4;
}

.link-hover { opacity: 0.68; }
.phone-consent { margin-top: 28rpx; }

button::after { border: 0; }
</style>
