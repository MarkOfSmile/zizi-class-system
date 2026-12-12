/**
 * 管理侧课本、课文与示范音频 API；全部接口要求当前用户为管理员。
 */
import { request } from './client';
import { putToPresignedUrl, resolveLocalFileSize } from './storage';
import type {
  AdminLessonDetail,
  SaveLessonRequest,
  SaveTextbookRequest,
  SaveTimingsRequest,
  Textbook,
  TextbookDetail,
  UploadGrant,
} from './types';

export interface AdminAudioFile {
  uri: string;
  name: string;
  mimeType: string;
  /** 文件字节数；未知时由客户端读取本地文件 */
  size?: number;
}

export type AudioUploadResult = AdminLessonDetail & { estimatedCount: number };

export const adminApi = {
  textbooks: {
    /** 全部课本（含统计）。 */
    list: () => request<Textbook[]>('/api/v1/admin/textbooks'),

    /** 课本详情与课文列表（含音频状态）。 */
    detail: (id: string) => request<TextbookDetail>(`/api/v1/admin/textbooks/${id}`),

    create: (input: SaveTextbookRequest) =>
      request<Textbook>('/api/v1/admin/textbooks', { method: 'POST', body: input }),

    update: (id: string, input: SaveTextbookRequest) =>
      request<Textbook>(`/api/v1/admin/textbooks/${id}`, { method: 'PUT', body: input }),

    remove: (id: string) =>
      request<void>(`/api/v1/admin/textbooks/${id}`, { method: 'DELETE' }),
  },

  lessons: {
    detail: (id: string) => request<AdminLessonDetail>(`/api/v1/admin/lessons/${id}`),

    create: (textbookId: string, input: SaveLessonRequest) =>
      request<AdminLessonDetail>(`/api/v1/admin/textbooks/${textbookId}/lessons`, {
        method: 'POST',
        body: input,
      }),

    update: (id: string, input: SaveLessonRequest) =>
      request<AdminLessonDetail>(`/api/v1/admin/lessons/${id}`, { method: 'PUT', body: input }),

    remove: (id: string) =>
      request<void>(`/api/v1/admin/lessons/${id}`, { method: 'DELETE' }),
  },

  /**
   * 上传整篇示范音频：申请登记凭证 → 直传 → 登记并转码定位。
   *
   * <p>onProgress 为直传进度（0~100 百分比）。</p>
   */
  uploadAudio: async (
    lessonId: string,
    file: AdminAudioFile,
    onProgress?: (percent: number) => void,
  ): Promise<AudioUploadResult> => {
    const size = file.size !== undefined && file.size > 0
      ? file.size
      : await resolveLocalFileSize(file.uri);
    const grant = await request<UploadGrant>(`/api/v1/admin/lessons/${lessonId}/audio/uploads`, {
      method: 'POST',
      body: { fileName: file.name, contentType: file.mimeType, size },
    });
    await putToPresignedUrl(grant.url, file.uri, file.mimeType, onProgress);
    return request<AudioUploadResult>(`/api/v1/admin/lessons/${lessonId}/audio/complete`, {
      method: 'POST',
      body: { uploadToken: grant.uploadToken },
      // 登记后服务器要转码并定位每句时间，比普通请求留更长时间。
      timeoutMs: 120_000,
    });
  },

  /** 保存逐句起止时间。 */
  saveTimings: (lessonId: string, timings: SaveTimingsRequest['timings']) =>
    request<AdminLessonDetail>(`/api/v1/admin/lessons/${lessonId}/audio/timings`, {
      method: 'PUT',
      body: { timings } satisfies SaveTimingsRequest,
    }),
};
