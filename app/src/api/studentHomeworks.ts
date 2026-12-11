/**
 * 学生作业 API：列表、详情、音频、听力、读/背评测与书写。
 */
import { API_BASE, getAuthToken, request, requestPage } from './client';
import type {
  HomeworkDetail,
  HomeworkSpeechResult,
  HomeworkSummary,
  HomeworkTaskResults,
  HomeworkTaskState,
  HomeworkWritingState,
  ListenProgressResult,
} from './types';
import { uploadForm } from './upload';

export interface MediaSource {
  uri: string;
  headers: Record<string, string>;
}

export interface EvaluateHomeworkInput {
  homeworkId: string;
  taskType: 2 | 3;
  lessonSnapshotId: string;
  seq: number;
  audioUri: string;
  audioName: string;
  mimeType: string;
}

function authHeaders(): Record<string, string> {
  const token = getAuthToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export const studentHomeworksApi = {
  listByClass: (classId: string, pageNum = 1, pageSize = 20) =>
    requestPage<HomeworkSummary>(`/api/v1/classes/${classId}/homeworks`, {
      query: { pageNum, pageSize },
    }),

  detail: (homeworkId: string) => request<HomeworkDetail>(`/api/v1/homeworks/${homeworkId}`),

  audioSource: (homeworkId: string, lessonSnapshotId: string): MediaSource => ({
    uri: `${API_BASE}/api/v1/homeworks/${homeworkId}/lessons/${lessonSnapshotId}/audio`,
    headers: authHeaders(),
  }),

  listenProgress: (homeworkId: string, lessonSnapshotId: string, positionMs: number) =>
    request<ListenProgressResult>(`/api/v1/homeworks/${homeworkId}/listen-progress`, {
      method: 'POST',
      body: { lessonSnapshotId, positionMs },
    }),

  evaluate: (input: EvaluateHomeworkInput) =>
    uploadForm<HomeworkSpeechResult>(`/api/v1/homeworks/${input.homeworkId}/speech-evaluations`, {
      fields: {
        taskType: input.taskType,
        lessonSnapshotId: input.lessonSnapshotId,
        seq: input.seq,
      },
      files: [
        {
          field: 'audio',
          file: {
            uri: input.audioUri,
            name: input.audioName,
            type: input.mimeType,
          },
        },
      ],
    }),

  submitTask: (homeworkId: string, taskType: 2 | 3) =>
    request<{ task: HomeworkTaskState }>(`/api/v1/homeworks/${homeworkId}/tasks/${taskType}/submit`, {
      method: 'POST',
    }),

  taskResults: (homeworkId: string, taskType: 2 | 3) =>
    request<HomeworkTaskResults>(`/api/v1/homeworks/${homeworkId}/tasks/${taskType}/results`),

  writing: (homeworkId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing`),

  uploadPhoto: (
    homeworkId: string,
    file: { uri: string; name: string; type: string },
    onProgress?: (percent: number) => void,
  ) =>
    uploadForm<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/photos`, {
      files: [{ field: 'photo', file }],
      onProgress,
    }),

  deletePhoto: (homeworkId: string, photoId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/photos/${photoId}`, {
      method: 'DELETE',
    }),

  submitWriting: (homeworkId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/submit`, {
      method: 'POST',
    }),

  writingPhotoSource: (homeworkId: string, photoId: string): MediaSource => ({
    uri: `${API_BASE}/api/v1/homeworks/${homeworkId}/writing/photos/${photoId}`,
    headers: authHeaders(),
  }),
};
