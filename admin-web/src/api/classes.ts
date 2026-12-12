import { queryString, request, requestPage } from './client';
import type { AdminClass, AdminClassDetail } from './types';

export function listClasses(keyword: string, pageNum: number, pageSize: number) {
  return requestPage<AdminClass>(
    `/api/v1/web-admin/classes${queryString({ keyword, pageNum, pageSize })}`,
  );
}

export function getClass(id: string): Promise<AdminClassDetail> {
  return request<AdminClassDetail>(`/api/v1/web-admin/classes/${id}`);
}

export function renameClass(id: string, name: string): Promise<AdminClass> {
  return request<AdminClass>(`/api/v1/web-admin/classes/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ name }),
  });
}

export function regenerateInviteCode(id: string): Promise<AdminClass> {
  return request<AdminClass>(`/api/v1/web-admin/classes/${id}/invite-code`, { method: 'POST' });
}

export function deleteClass(id: string): Promise<void> {
  return request<void>(`/api/v1/web-admin/classes/${id}`, { method: 'DELETE' });
}
