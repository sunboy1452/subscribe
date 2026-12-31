import { http } from 'uview-pro'
import { MINI_PROGRAM_TOKEN_KEY } from '@/common/auth-guard'
import { apiBaseUrl } from '@/common/http.interceptor'

export interface MiniProgramUserInfo {
  id: string
  name: string
  realName: string | null
  avatar: string | null
  gender: string | null
  email: string | null
  phone: string
  department: string
  added: string
  status: 'enabled' | 'disabled'
  userType: string
}

export interface MiniProgramSession {
  token: string
  expiresAt: string
}

interface ApiEnvelope<T> {
  data: T
}

export function useMiniProgramAuthApi() {
  async function loginWithWechat(code: string) {
    const response = await http.post<ApiEnvelope<MiniProgramSession>>('/api/mini/auth/wechat', { code })
    return response.data
  }

  async function updatePhone(phoneCode: string) {
    const response = await http.post<ApiEnvelope<MiniProgramUserInfo>>('/api/mini/auth/phone', { phoneCode })
    return response.data
  }

  async function currentUser() {
    const response = await http.get<ApiEnvelope<MiniProgramUserInfo>>('/api/mini/users/me')
    return response.data
  }

  async function updateProfile(nickname: string) {
    const response = await http.put<ApiEnvelope<MiniProgramUserInfo>>('/api/mini/users/me/profile', { nickname })
    return response.data
  }

  async function uploadAvatar(filePath: string) {
    const token = uni.getStorageSync(MINI_PROGRAM_TOKEN_KEY) as string
    if (!token)
      throw new Error('登录状态已失效，请重新登录')

    return new Promise<MiniProgramUserInfo>((resolve, reject) => {
      uni.uploadFile({
        url: `${apiBaseUrl}/api/mini/users/me/avatar`,
        filePath,
        name: 'file',
        header: { Authorization: `Bearer ${token}` },
        success: (result) => {
          let responseBody: ApiEnvelope<MiniProgramUserInfo> & { error?: { message?: string } }
          try {
            responseBody = typeof result.data === 'string'
              ? JSON.parse(result.data) as ApiEnvelope<MiniProgramUserInfo> & { error?: { message?: string } }
              : result.data as ApiEnvelope<MiniProgramUserInfo> & { error?: { message?: string } }
          }
          catch {
            reject(new Error('头像上传响应异常，请稍后重试'))
            return
          }

          if (result.statusCode >= 200 && result.statusCode < 300 && responseBody?.data) {
            resolve(responseBody.data)
          }
          else {
            reject(new Error(responseBody?.error?.message || '头像上传失败，请重试'))
          }
        },
        fail: () => reject(new Error('头像上传失败，请检查网络后重试')),
      })
    })
  }

  async function logout() {
    const response = await http.post<ApiEnvelope<{ success: boolean }>>('/api/mini/auth/logout', {})
    return response.data
  }

  return { loginWithWechat, updatePhone, currentUser, updateProfile, uploadAvatar, logout }
}
