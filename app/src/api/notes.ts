/**
 * 示例笔记 API。
 */
import { request, requestPage } from './client';
import type { Note, NoteInput } from './types';

export const notesApi = {
  list: (pageNum = 1, pageSize = 20) =>
    requestPage<Note>('/api/v1/notes', { query: { pageNum, pageSize } }),

  detail: (id: string) => request<Note>(`/api/v1/notes/${id}`),

  create: (input: NoteInput) =>
    request<Note>('/api/v1/notes', { method: 'POST', body: input }),

  update: (id: string, input: NoteInput) =>
    request<Note>(`/api/v1/notes/${id}`, { method: 'PUT', body: input }),

  remove: (id: string) => request<void>(`/api/v1/notes/${id}`, { method: 'DELETE' }),
};
