import { queryString, request, requestPage } from './client';
import type { AdminUser, AdminUserDetail } from './types';

export function listUsers(keyword: string, pageNum: number, pageSize: number) {
  return requestPage<AdminUser>(
    `/api/v1/web-admin/users${queryString({ keyword, pageNum, pageSize })}`,
  );
}

export function getUser(id: string): Promise<AdminUserDetail> {
  return request<AdminUserDetail>(`/api/v1/web-admin/users/${id}`);
}

export function setUserTeacher(id: string, teacher: boolean): Promise<AdminUser> {
  return request<AdminUser>(`/api/v1/web-admin/users/${id}/teacher`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ teacher }),
  });
}

export function deleteUser(id: string): Promise<void> {
  return request<void>(`/api/v1/web-admin/users/${id}`, { method: 'DELETE' });
}
