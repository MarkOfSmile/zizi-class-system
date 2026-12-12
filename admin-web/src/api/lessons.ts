import { ApiError, request, resolveStorageUrl } from './client';
import type {
  AdminLesson,
  AdminLessonAudio,
  SaveLessonRequest,
  SaveTimingsRequest,
} from './types';

export interface AudioUploadRequest {
  fileName: string;
  contentType: string;
  size: number;
}

export interface AudioUploadTicket {
  uploadToken: string;
  url: string;
  method: string;
  expiresAt: string;
}

export interface AudioLink {
  audioVersion: string;
  url: string;
  expiresAt: string;
  size: string;
  contentType: string | null;
  durationMs: number | null;
  fileName: string | null;
}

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

export function requestAudioUpload(
  id: string,
  body: AudioUploadRequest,
): Promise<AudioUploadTicket> {
  return request<AudioUploadTicket>(`/api/v1/web-admin/lessons/${id}/audio/uploads`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body),
  });
}

export function completeAudioUpload(
  id: string,
  uploadToken: string,
): Promise<AdminLessonAudio> {
  return request<AdminLessonAudio>(`/api/v1/web-admin/lessons/${id}/audio/complete`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ uploadToken }),
  });
}

export async function fetchAudioLink(id: string): Promise<AudioLink> {
  const link = await request<AudioLink>(`/api/v1/web-admin/lessons/${id}/audio`);
  return { ...link, url: resolveStorageUrl(link.url) };
}

/**
 * 直传到预签名地址：不携带登录令牌，也不解析统一响应；非 2xx 一律视为失败。
 */
export function uploadToPresignedUrl(
  url: string,
  file: File,
  contentType: string,
  onProgress?: (percent: number) => void,
): Promise<void> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open('PUT', resolveStorageUrl(url));
    xhr.setRequestHeader('Content-Type', contentType);
    xhr.upload.onprogress = (event) => {
      if (event.lengthComputable && onProgress) {
        onProgress(Math.round((event.loaded / event.total) * 100));
      }
    };
    xhr.onload = () => {
      if (xhr.status >= 200 && xhr.status < 300) {
        onProgress?.(100);
        resolve();
        return;
      }
      reject(new ApiError(String(xhr.status || '300'), `上传失败（${xhr.status || '未知状态'}）`));
    };
    xhr.onerror = () => reject(new ApiError('-1', '网络异常，上传失败，请稍后重试'));
    xhr.onabort = () => reject(new ApiError('-1', '上传已取消'));
    xhr.send(file);
  });
}

/**
 * 解析直链过期时间：兼容 epoch 毫秒字符串、数字与 ISO 时间。
 */
export function audioLinkExpiresAtMs(expiresAt: string | number | null | undefined): number {
  if (expiresAt === null || expiresAt === undefined || expiresAt === '') {
    return 0;
  }
  const numeric = typeof expiresAt === 'number' ? expiresAt : Number(expiresAt);
  if (Number.isFinite(numeric) && numeric > 0) {
    return numeric;
  }
  const parsed = Date.parse(String(expiresAt));
  return Number.isFinite(parsed) ? parsed : 0;
}
