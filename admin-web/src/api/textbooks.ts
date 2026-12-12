import { request } from './client';
import type { Textbook, TextbookDetail } from './types';

export function listTextbooks(): Promise<Textbook[]> {
  return request<Textbook[]>('/api/v1/web-admin/textbooks');
}

export function createTextbook(grade: number, semester: number): Promise<Textbook> {
  return request<Textbook>('/api/v1/web-admin/textbooks', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ grade, semester }),
  });
}

export function updateTextbook(id: string, grade: number, semester: number): Promise<Textbook> {
  return request<Textbook>(`/api/v1/web-admin/textbooks/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ grade, semester }),
  });
}

export function getTextbook(id: string): Promise<TextbookDetail> {
  return request<TextbookDetail>(`/api/v1/web-admin/textbooks/${id}`);
}

export function deleteTextbook(id: string): Promise<void> {
  return request<void>(`/api/v1/web-admin/textbooks/${id}`, { method: 'DELETE' });
}
