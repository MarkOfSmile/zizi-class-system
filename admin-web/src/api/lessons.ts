import { ApiError, notifyUnauthorized, request } from './client';
import { loadSession } from '../auth/session';
import type {
  AdminLesson,
  AdminLessonAudio,
  ResponseResult,
  SaveLessonRequest,
  SaveTimingsRequest,
} from './types';

export function createLesson(textbookId: string, body: SaveLessonRequest): Promise<AdminLesson> {
  return request<AdminLesson>(`/api/v1/web-admin/textbooks/${textbookId}/lessons`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function getLesson(id: string): Promise<AdminLesson> {
  return request<AdminLesson>(`/api/v1/web-admin/lessons/${id}`);
}

export function updateLesson(id: string, body: SaveLessonRequest): Promise<AdminLesson> {
  return request<AdminLesson>(`/api/v1/web-admin/lessons/${id}`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function deleteLesson(id: string): Promise<void> {
  return request<void>(`/api/v1/web-admin/lessons/${id}`, { method: 'DELETE' });
}

export function saveLessonTimings(id: string, body: SaveTimingsRequest): Promise<AdminLesson> {
  return request<AdminLesson>(`/api/v1/web-admin/lessons/${id}/audio/timings`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function uploadLessonAudio(
  id: string,
  file: File,
  onProgress?: (percent: number) => void,
): Promise<AdminLessonAudio> {
  const session = loadSession();
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('POST', `/api/v1/web-admin/lessons/${id}/audio`);
    if (session) {
      xhr.setRequestHeader('Authorization', `Bearer ${session.token}`);
    }
    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    };
    xhr.onload = () => {
      try {
        const body = JSON.parse(xhr.responseText) as ResponseResult<AdminLessonAudio>;
        if (body.code === '302' || body.code === '303') {
          notifyUnauthorized();
          reject(new ApiError(body.code, body.message || '登录已失效，请重新登录'));
          return;
        }
        if (body.code !== '200') {
          reject(new ApiError(body.code, body.message || '上传失败'));
          return;
        }
        resolve(body.data);
      } catch {
        reject(new ApiError('300', '上传响应解析失败'));
      }
    };
    xhr.onerror = () => reject(new ApiError('-1', '网络异常，请稍后重试'));
    const form = new FormData();
    form.append('audio', file);
    xhr.send(form);
  });
}
