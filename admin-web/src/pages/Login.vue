<script setup lang="ts">
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi, clearAdminSession, saveAdminSession } from '@/api'

type LoginMode = 'password' | 'sms'

const rememberedName = localStorage.getItem('yue-admin-username') || ''
const mode = ref<LoginMode>('password')
const username = ref(rememberedName)
const password = ref('')
const verificationCode = ref('')
const rememberAccount = ref(Boolean(rememberedName))
const showPassword = ref(false)
const errorMessage = ref('')
const isSubmitting = ref(false)
const route = useRoute()
const router = useRouter()
const credential = computed({
  get: () => mode.value === 'sms' ? verificationCode.value : password.value,
  set: (value: string) => {
    if (mode.value === 'sms') verificationCode.value = value
    else password.value = value
  },
})

function changeMode(nextMode: LoginMode) {
  mode.value = nextMode
  errorMessage.value = ''
}

async function submitLogin() {
  errorMessage.value = ''

  if (!username.value.trim()) {
    errorMessage.value = mode.value === 'sms' ? '请输入手机号。' : '请输入后台登录账号。'
    return
  }

  if (mode.value === 'sms') {
    errorMessage.value = '短信登录暂未开通，请使用账号密码登录。'
    return
  }

  if (!password.value) {
    errorMessage.value = '请输入登录密码。'
    return
  }

  if (rememberAccount.value) {
    localStorage.setItem('yue-admin-username', username.value.trim())
  } else {
    localStorage.removeItem('yue-admin-username')
  }

  isSubmitting.value = true
  try {
    const result = await authApi.login(username.value.trim(), password.value)
    saveAdminSession(result.token)
    const currentAdmin = await authApi.currentUser()
    saveAdminSession(result.token, currentAdmin)
    const target = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    await router.replace(target === '/login' ? '/' : target)
  } catch (error) {
    clearAdminSession()
    errorMessage.value = error instanceof Error ? error.message : '登录失败，请稍后重试。'
  } finally {
    isSubmitting.value = false
  }
}

function requestVerificationCode() {
  errorMessage.value = '短信登录暂未开通，请使用账号密码登录。'
}

function requestPasswordHelp() {
  errorMessage.value = '请联系管理员重置登录密码。'
}

function contactAdmin() {
  errorMessage.value = '请联系系统管理员获取登录账号或重置密码。'
}
</script>

<template>
  <main class="login-page">
    <section class="brand-panel" aria-label="悦管家品牌介绍">
      <img class="brand-logo" src="/assets/img-3e41db9a.png" alt="悦管家 YUE SERVICE" />
      <img class="brand-heart" src="/assets/img-59381efb.svg" alt="" aria-hidden="true" />
      <h2 class="brand-title">用心做好每一餐</h2>
      <img class="brand-underline" src="/assets/img-8dc1efc4.svg" alt="" aria-hidden="true" />
      <p class="brand-caption">从菜品上架到接单备餐，轻松管理食堂日常。</p>
      <img class="brand-tablecloth" src="/assets/img-7a9f4c55.svg" alt="" aria-hidden="true" />
      <img class="brand-bowl" src="/assets/img-fc0547c6.svg" alt="" aria-hidden="true" />
    </section>

    <section class="login-panel" aria-label="商户后台登录">
      <el-button class="contact-admin" text @click="contactAdmin">
        <img src="/assets/img-5c7d9c3a.svg" alt="" aria-hidden="true" />
        <span>联系管理员</span>
      </el-button>

      <header class="login-intro">
        <h1>欢迎回来</h1>
        <p>请登录悦管家商户后台</p>
      </header>

      <form class="login-form" :class="{ 'has-error': errorMessage }" @submit.prevent="submitLogin">
        <div class="login-tabs" role="tablist" aria-label="选择登录方式">
          <el-button
            id="password-tab"
            class="login-tab"
            text
            :class="{ active: mode === 'password' }"
            type="button"
            role="tab"
            :aria-selected="mode === 'password'"
            aria-controls="login-form-panel"
            @click="changeMode('password')"
          >
            账号密码
          </el-button>
          <el-button
            id="sms-tab"
            class="login-tab"
            text
            :class="{ active: mode === 'sms' }"
            type="button"
            role="tab"
            :aria-selected="mode === 'sms'"
            aria-controls="login-form-panel"
            @click="changeMode('sms')"
          >
            短信验证码
          </el-button>
        </div>

        <div id="login-form-panel" class="login-fields" role="tabpanel" :aria-labelledby="mode === 'password' ? 'password-tab' : 'sms-tab'">
          <label class="field-label" for="admin-username">{{ mode === 'sms' ? '手机号' : '账号' }}</label>
          <div class="field-control">
            <img class="field-icon account-icon" src="/assets/img-0027b29e.svg" alt="" aria-hidden="true" />
            <el-input
              id="admin-username"
              v-model="username"
              :autocomplete="mode === 'sms' ? 'tel' : 'username'"
              :inputmode="mode === 'sms' ? 'tel' : 'text'"
              :placeholder="mode === 'sms' ? '请输入手机号' : '请输入后台登录账号'"
              type="text"
              class="login-element-input"
              @input="errorMessage = ''"
            />
          </div>

          <label class="field-label second-label" for="admin-credential">{{ mode === 'sms' ? '验证码' : '密码' }}</label>
          <div class="field-control">
            <img
              class="field-icon credential-icon"
              :src="mode === 'sms' ? '/assets/img-0027b29e.svg' : '/assets/img-2f81e501.svg'"
              alt=""
              aria-hidden="true"
            />
            <el-input
              id="admin-credential"
              v-model="credential"
              :autocomplete="mode === 'sms' ? 'one-time-code' : 'current-password'"
              :placeholder="mode === 'sms' ? '请输入短信验证码' : '请输入登录密码'"
              :type="mode === 'sms' ? 'text' : (showPassword ? 'text' : 'password')"
              class="login-element-input"
              @input="errorMessage = ''"
            />
            <el-button
              v-if="mode === 'sms'"
              class="code-button"
              text
              @click="requestVerificationCode"
            >
              获取验证码
            </el-button>
            <el-button
              v-else
              class="password-toggle"
              text
              :aria-label="showPassword ? '隐藏密码' : '显示密码'"
              @click="showPassword = !showPassword"
            >
              <span v-if="!showPassword" class="u-iconfont uicon-eye-fill" aria-hidden="true"></span>
              <span v-else class="u-iconfont uicon-eye-off" aria-hidden="true"></span>
            </el-button>
          </div>

          <div class="login-options">
            <el-checkbox v-model="rememberAccount" class="remember-option">记住账号</el-checkbox>
            <el-button v-if="mode === 'password'" class="forgot-password" text @click="requestPasswordHelp">忘记密码？</el-button>
          </div>

          <p v-if="errorMessage" class="login-feedback" role="alert">{{ errorMessage }}</p>

          <el-button class="login-submit" native-type="submit" :loading="isSubmitting">
            <span>{{ isSubmitting ? '正在登录…' : '登录管理后台' }}</span>
            <img src="/assets/img-246c743c.svg" alt="" aria-hidden="true" />
          </el-button>

          <p class="permission-note">
            <img src="/assets/img-380b690f.svg" alt="" aria-hidden="true" />
            <span>仅限已授权的商户及运营人员登录</span>
          </p>
        </div>
      </form>
    </section>
  </main>
</template>

<style scoped>
.login-page{display:grid;grid-template-columns:46.666667% 53.333333%;width:100%;min-height:100vh;overflow:hidden;border-radius:24px;background:#fff;color:#39251e;font-family:'Noto Sans SC','Microsoft YaHei',sans-serif;box-shadow:0 10px 25px rgba(81,43,16,.1)}
:global(body:has(.login-page)){background:#f3efe9}
.brand-panel{position:relative;min-width:0;min-height:100vh;overflow:hidden;background:linear-gradient(167.7deg,#fffdf7 0%,#fff2ce 33%,#ffdb86 75%,#ffbc4a 100%)}
.brand-logo{position:absolute;z-index:2;top:49px;left:62px;width:136px;height:70px;object-fit:contain}
.brand-title{position:absolute;z-index:2;top:172px;left:62px;margin:0;color:#39251e;font-size:48px;font-weight:700;line-height:1.46;letter-spacing:0;white-space:nowrap}
.brand-underline{position:absolute;z-index:2;top:230px;left:32.29%;width:204px;height:19px;object-fit:contain}
.brand-caption{position:absolute;z-index:2;top:263px;left:65px;margin:0;color:#765237;font-size:18px;font-weight:400;line-height:1.45;white-space:nowrap}
.brand-heart{position:absolute;z-index:2;top:18.26%;left:59.77%;width:42px;height:39px;object-fit:fill}
.brand-tablecloth{position:absolute;right:0;bottom:-20px;left:0;width:100%;height:33.33%;object-fit:cover;object-position:center}
.brand-bowl{position:absolute;z-index:1;top:35.78%;left:1.49%;width:97.02%;height:58.89%;object-fit:cover;object-position:center}
.login-panel{position:relative;min-width:0;min-height:100vh;background:#fff}
.contact-admin.el-button{position:absolute;top:32px;right:30px;display:flex;align-items:center;gap:9px;width:144px;min-height:44px;margin:0;padding:0 8px 0 10px;border:0;border-radius:8px;background:transparent;color:#776359;font-size:15px;cursor:pointer;transition:background .16s,color .16s}
.contact-admin:hover{background:#fff7ed;color:#b5491c}
.contact-admin:focus-visible,.forgot-password:focus-visible,.login-tab:focus-visible,.password-toggle:focus-visible,.code-button:focus-visible,.login-submit:focus-visible{outline:3px solid rgba(181,73,28,.25);outline-offset:3px}
.contact-admin img{width:20px;height:20px;object-fit:contain}
.login-intro{position:absolute;top:156px;left:50%;width:min(432px,calc(100% - 64px));transform:translateX(-50%)}
.login-intro h1{margin:0;color:#39251e;font-size:36px;font-weight:700;line-height:1.45}
.login-intro p{margin:14px 0 0;color:#776359;font-size:16px;line-height:1.45}
.login-form{position:absolute;top:277px;left:50%;width:min(432px,calc(100% - 64px));height:480px;transform:translateX(-50%)}
.login-tabs{position:absolute;top:0;right:0;left:0;display:flex;align-items:stretch;height:48px;gap:39px;border-bottom:1px solid #ede5dd}
.login-tab.el-button{position:relative;display:flex;align-items:flex-start;min-height:44px;margin:0;padding:0;border:0;border-radius:0;background:transparent;color:#776359;font-size:17px;line-height:1.5;cursor:pointer}
.login-tab.active{color:#b5491c}
.login-tab.active::after{position:absolute;right:0;bottom:0;left:0;height:3px;border-radius:2px;background:#eb6418;content:''}
.field-label{position:absolute;top:75px;left:0;color:#39251e;font-size:15px;line-height:1.47}
.field-control{position:absolute;top:108px;right:0;left:0;display:flex;align-items:center;height:54px;border:1.2px solid #dad0c7;border-radius:12px;background:#fff;transition:border-color .16s,box-shadow .16s}
.field-control:focus-within{border-color:#da5415;box-shadow:0 0 0 3px rgba(218,84,21,.1)}
.field-control input{width:100%;height:100%;min-width:0;padding:0 42px 0 53px;border:0;outline:0;border-radius:inherit;background:transparent;color:#39251e;font-size:15px}
.field-control .login-element-input{flex:1;height:100%;min-width:0}
.field-control .login-element-input :deep(.el-input__wrapper){height:100%;padding:0 42px 0 53px;border-radius:inherit;background:transparent;box-shadow:none}
.field-control .login-element-input :deep(.el-input__wrapper:hover),.field-control .login-element-input :deep(.el-input__wrapper.is-focus){box-shadow:none}
.field-control .login-element-input :deep(.el-input__inner){height:100%;color:#39251e;font-size:15px}
.field-control .login-element-input :deep(.el-input__inner::placeholder){color:#82766d;opacity:1}
.field-control input::placeholder{color:#82766d;opacity:1}
.field-icon{position:absolute;top:15px;left:17px;width:22px;height:22px;object-fit:contain}
.account-icon{width:22px;height:22px}
.credential-icon{width:22px;height:22px}
.second-label{top:184px}
.second-label+.field-control{top:217px}
.password-toggle{position:absolute;top:4px;right:5px;display:grid;width:44px;height:44px;place-items:center;border:0;border-radius:8px;background:transparent;cursor:pointer}
.password-toggle .u-iconfont{color:#645248;font-size:21px;line-height:1}
.code-button{position:absolute;right:7px;min-height:40px;padding:0 10px;border:0;border-radius:8px;background:#fff2e4;color:#b5491c;font-size:13px;cursor:pointer}
.login-options{position:absolute;top:281px;right:0;left:0;display:flex;align-items:center;justify-content:space-between;height:44px;color:#645248;font-size:14px}
.remember-option{position:relative;display:flex;align-items:center;min-height:40px;cursor:pointer}
.remember-option :deep(.el-checkbox__label){padding-left:9px;color:#645248;font-size:14px}
.remember-option :deep(.el-checkbox__inner){width:20px;height:20px;border-color:#ac9a8b;border-radius:5px}
.remember-option :deep(.el-checkbox__input.is-checked .el-checkbox__inner){border-color:#da5415;background:#da5415}
.remember-option :deep(.el-checkbox__inner::after){top:3px;left:6px;width:4px;height:8px;border-width:0 2px 2px 0}
.remember-option input{position:absolute;width:1px;height:1px;opacity:0}
.custom-checkbox{display:grid;width:17px;height:17px;place-items:center;border:1.3px solid #ac9a8b;border-radius:4px;background:#fff;transition:.15s}
.custom-checkbox svg{width:13px;height:13px;fill:none;stroke:#fff;stroke-linecap:round;stroke-linejoin:round;stroke-width:2;opacity:0}
.remember-option input:checked+.custom-checkbox{border-color:#da5415;background:#da5415}
.remember-option input:checked+.custom-checkbox svg{opacity:1}
.remember-option input:focus-visible+.custom-checkbox{outline:3px solid rgba(218,84,21,.2);outline-offset:2px}
.forgot-password{padding:7px 0;border:0;background:transparent;color:#b5491c;font-size:14px;cursor:pointer}
.login-submit.el-button{position:absolute;top:346px;right:0;left:0;display:flex;align-items:center;justify-content:center;gap:10px;width:100%;height:56px;margin:0;padding:0;border:0;border-radius:12px;background:linear-gradient(127.34deg,#da5415 0%,#c9420b 100%);color:#fff;font-size:17px;font-weight:500;box-shadow:0 7px 16px rgba(207,76,16,.16);cursor:pointer;transition:filter .18s,transform .18s,box-shadow .18s}
.login-submit:hover{transform:translateY(-1px);filter:brightness(.97);box-shadow:0 9px 20px rgba(207,76,16,.2)}
.login-submit:active{transform:translateY(0)}
.login-submit img{width:22px;height:22px;object-fit:contain}
.permission-note{position:absolute;top:420px;right:0;left:0;display:flex;align-items:center;justify-content:center;gap:8px;margin:0;color:#776359;font-size:14px;line-height:1.45}
.permission-note img{width:18px;height:18px;object-fit:contain}
.login-feedback{position:absolute;top:405px;right:0;left:0;margin:0;color:#b95043;font-size:13px;line-height:1.45;text-align:center}
.login-form.has-error .permission-note{top:448px}
@media(max-width:900px){.login-page{display:flex;flex-direction:column;overflow:visible;border-radius:0;box-shadow:none}.brand-panel{flex:none;min-height:300px;height:300px}.brand-logo{top:24px;left:26px;width:130px;height:auto}.brand-title{top:100px;left:26px;font-size:32px}.brand-underline{top:149px;left:190px;width:136px;height:auto}.brand-caption{top:158px;left:28px;font-size:14px}.brand-heart{top:95px;right:24px;left:auto;width:30px;height:28px}.brand-tablecloth{display:none}.brand-bowl{top:190px;right:12px;left:auto;width:130px;height:104px}.login-panel{flex:1;min-height:650px;padding:0 24px 36px}.contact-admin{top:18px;right:18px;min-height:42px;font-size:13px}.login-intro{position:relative;top:auto;left:auto;width:min(432px,100%);margin:38px auto 0;transform:none}.login-intro h1{font-size:30px}.login-intro p{margin-top:9px;font-size:14px}.login-form{position:relative;top:auto;left:auto;width:min(432px,100%);height:480px;margin:25px auto 0;transform:none}}
@media(max-width:480px){.brand-panel{height:250px;min-height:250px}.brand-logo{top:20px;left:22px;width:118px}.brand-title{top:94px;left:22px;font-size:28px}.brand-underline{top:137px;left:160px;width:118px}.brand-caption{top:146px;left:24px;font-size:12px}.brand-bowl{top:165px;right:8px;width:100px;height:80px}.brand-heart{top:86px;right:18px;width:24px;height:23px}.login-panel{min-height:650px;padding-right:22px;padding-left:22px}.login-intro{margin-top:34px}.login-form{margin-top:22px}.login-tabs{gap:29px}.login-tab{font-size:16px}.field-control input{padding-left:48px;font-size:14px}.login-feedback{font-size:12px}}
@media(max-height:760px) and (min-width:901px){.brand-panel,.login-panel{min-height:760px}}
</style>
