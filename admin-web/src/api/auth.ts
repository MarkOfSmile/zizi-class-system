import { request } from './client';
import type { LoginResult } from './types';

export function login(username: string, password: string): Promise<LoginResult> {
  return request<LoginResult>('/api/v1/web-admin/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password }),
  });
}

export function me(): Promise<{ username: string }> {
  return request<{ username: string }>('/api/v1/web-admin/auth/me');
}
