/**
 * 管理侧课本、课文与示范音频 API；全部接口要求当前用户为管理员。
 */
import { request } from './client';
import type {
  AdminLessonDetail,
  SaveLessonRequest,
  SaveTextbookRequest,
  SaveTimingsRequest,
  Textbook,
  TextbookDetail,
} from './types';
import { uploadForm, type UploadFileInput } from './upload';

export interface AdminAudioFile {
  uri: string;
  name: string;
  mimeType: string;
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

  /** 上传整篇示范音频；onProgress 为 0~100 百分比。 */
  uploadAudio: (
    lessonId: string,
    file: AdminAudioFile,
    onProgress?: (percent: number) => void,
  ): Promise<AudioUploadResult> => {
    const uploadFile: UploadFileInput = {
      uri: file.uri,
      name: file.name,
      type: file.mimeType,
    };
    return uploadForm<AudioUploadResult>(`/api/v1/admin/lessons/${lessonId}/audio`, {
      files: [{ field: 'audio', file: uploadFile }],
      onProgress,
    });
  },

  /** 保存逐句起止时间。 */
  saveTimings: (lessonId: string, timings: SaveTimingsRequest['timings']) =>
    request<AdminLessonDetail>(`/api/v1/admin/lessons/${lessonId}/audio/timings`, {
      method: 'PUT',
      body: { timings } satisfies SaveTimingsRequest,
    }),
};
