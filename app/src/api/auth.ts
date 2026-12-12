/**
 * 认证与用户资料 API。
 */
import { request } from './client';
import type { LoginResult, User } from './types';

export const authApi = {
  /** 手机号 + 密码登录：未注册手机号自动创建账号。 */
  phoneLogin: (phone: string, password: string) =>
    request<LoginResult>('/api/v1/auth/phone-login', {
      method: 'POST',
      body: { phone, password },
    }),

  /** 查询当前登录用户资料。 */
  profile: () => request<User>('/api/v1/users/me'),
};
