/**
 * 学生作业 API：列表、详情、音频直链、听力进度、任务提交与书写照片直传。
 */
import { request, requestPage } from './client';
import type {
  AudioLink,
  HomeworkDetail,
  HomeworkSummary,
  HomeworkTaskResults,
  HomeworkTaskState,
  HomeworkWritingState,
  ListenProgressResult,
  SentenceResult,
  UploadGrant,
} from './types';

/** 作业读/背单句上报的响应：服务器返回本句结果与任务进度。 */
export interface HomeworkSpeechResult {
  sentence: SentenceResult;
  task: HomeworkTaskState;
}

/** 上报一次端侧读/背评测结果，由服务器对齐、计算最好一次并更新任务进度。 */
export function reportHomeworkSpeechResult(
  homeworkId: string,
  payload: {
    taskType: 2 | 3;
    lessonSnapshotId: string;
    seq: number;
    voiceId?: string;
    result: unknown;
  },
): Promise<HomeworkSpeechResult> {
  return request<HomeworkSpeechResult>(`/api/v1/homeworks/${homeworkId}/speech-results`, {
    method: 'POST',
    body: payload,
  });
}

/** 作业快照音频的版本与签名直链；播放前由 offline 音频缓存按需调用。 */
export function fetchHomeworkAudio(
  homeworkId: string,
  lessonSnapshotId: string,
): Promise<AudioLink> {
  return request<AudioLink>(
    `/api/v1/homeworks/${homeworkId}/lessons/${lessonSnapshotId}/audio`,
  );
}

/** 申请书写照片的上传登记凭证与直传地址。 */
export function requestWritingPhotoUpload(
  homeworkId: string,
  file: { fileName: string; contentType: string; size: number },
): Promise<UploadGrant> {
  return request<UploadGrant>(`/api/v1/homeworks/${homeworkId}/writing/photo-uploads`, {
    method: 'POST',
    body: file,
  });
}

/** 直传完成后登记；返回最新书写任务状态与照片直链。 */
export function completeWritingPhotoUpload(
  homeworkId: string,
  uploadToken: string,
): Promise<HomeworkWritingState> {
  return request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/photos`, {
    method: 'POST',
    body: { uploadToken },
  });
}

export const studentHomeworksApi = {
  listByClass: (classId: string, pageNum = 1, pageSize = 20) =>
    requestPage<HomeworkSummary>(`/api/v1/classes/${classId}/homeworks`, {
      query: { pageNum, pageSize },
    }),

  detail: (homeworkId: string) => request<HomeworkDetail>(`/api/v1/homeworks/${homeworkId}`),

  fetchAudio: fetchHomeworkAudio,

  reportSpeechResult: reportHomeworkSpeechResult,

  listenProgress: (homeworkId: string, lessonSnapshotId: string, positionMs: number) =>
    request<ListenProgressResult>(`/api/v1/homeworks/${homeworkId}/listen-progress`, {
      method: 'POST',
      body: { lessonSnapshotId, positionMs },
    }),

  submitTask: (homeworkId: string, taskType: 2 | 3) =>
    request<{ task: HomeworkTaskState }>(`/api/v1/homeworks/${homeworkId}/tasks/${taskType}/submit`, {
      method: 'POST',
    }),

  taskResults: (homeworkId: string, taskType: 2 | 3) =>
    request<HomeworkTaskResults>(`/api/v1/homeworks/${homeworkId}/tasks/${taskType}/results`),

  writing: (homeworkId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing`),

  requestPhotoUpload: requestWritingPhotoUpload,

  completePhotoUpload: completeWritingPhotoUpload,

  deletePhoto: (homeworkId: string, photoId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/photos/${photoId}`, {
      method: 'DELETE',
    }),

  submitWriting: (homeworkId: string) =>
    request<HomeworkWritingState>(`/api/v1/homeworks/${homeworkId}/writing/submit`, {
      method: 'POST',
    }),
};
