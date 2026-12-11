/**
 * 老师班级、作业与周汇总 API。
 */
import { API_BASE, getAuthToken, request, requestPage } from './client';
import type {
  ClassDetail,
  ClassMember,
  ClassSummary,
  HomeworkEditDetail,
  HomeworkWritingState,
  PublishHomeworkRequest,
  SummaryStudentDetail,
  UpdateHomeworkRequest,
  WeeklySummary,
} from './types';
import type { MediaSource } from './studentHomeworks';

function authHeaders(): Record<string, string> {
  const token = getAuthToken();
  return token ? { Authorization: `Bearer ${token}` } : {};
}

export const teacherApi = {
  classes: {
    list: () => request<ClassSummary[]>('/api/v1/teacher/classes'),

    create: (name: string) =>
      request<ClassSummary>('/api/v1/teacher/classes', { method: 'POST', body: { name } }),

    detail: (classId: string) => request<ClassDetail>(`/api/v1/teacher/classes/${classId}`),

    rename: (classId: string, name: string) =>
      request<ClassSummary>(`/api/v1/teacher/classes/${classId}`, { method: 'PUT', body: { name } }),

    remove: (classId: string) =>
      request<void>(`/api/v1/teacher/classes/${classId}`, { method: 'DELETE' }),

    regenerateInviteCode: (classId: string) =>
      request<ClassSummary>(`/api/v1/teacher/classes/${classId}/invite-code`, { method: 'POST' }),
  },

  members: {
    add: (classId: string, displayName: string) =>
      request<ClassMember>(`/api/v1/teacher/classes/${classId}/members`, {
        method: 'POST',
        body: { displayName },
      }),

    rename: (classId: string, memberId: string, displayName: string) =>
      request<ClassMember>(`/api/v1/teacher/classes/${classId}/members/${memberId}`, {
        method: 'PUT',
        body: { displayName },
      }),

    remove: (classId: string, memberId: string) =>
      request<void>(`/api/v1/teacher/classes/${classId}/members/${memberId}`, { method: 'DELETE' }),
  },

  homeworks: {
    listByClass: (classId: string, pageNum = 1, pageSize = 20) =>
      requestPage<HomeworkEditDetail>(`/api/v1/teacher/classes/${classId}/homeworks`, {
        query: { pageNum, pageSize },
      }),

    publish: (body: PublishHomeworkRequest) =>
      request<HomeworkEditDetail>('/api/v1/teacher/homeworks', { method: 'POST', body }),

    update: (homeworkId: string, body: UpdateHomeworkRequest) =>
      request<HomeworkEditDetail>(`/api/v1/teacher/homeworks/${homeworkId}`, {
        method: 'PUT',
        body,
      }),

    detail: (homeworkId: string) =>
      request<HomeworkEditDetail>(`/api/v1/teacher/homeworks/${homeworkId}`),
  },

  summaries: {
    list: (classId: string, pageNum = 1, pageSize = 20) =>
      requestPage<WeeklySummary>(`/api/v1/teacher/classes/${classId}/weekly-summaries`, {
        query: { pageNum, pageSize },
      }),

    detail: (summaryId: string) =>
      request<WeeklySummary>(`/api/v1/teacher/weekly-summaries/${summaryId}`),

    studentDetail: (summaryId: string, memberId: string) =>
      request<SummaryStudentDetail>(
        `/api/v1/teacher/weekly-summaries/${summaryId}/members/${memberId}`,
      ),
  },

  gradeWriting: (homeworkId: string, memberId: string, passed: boolean) =>
    request<HomeworkWritingState>(
      `/api/v1/teacher/homeworks/${homeworkId}/members/${memberId}/writing/grade`,
      { method: 'PUT', body: { passed } },
    ),

  writingPhotoSource: (homeworkId: string, memberId: string, photoId: string): MediaSource => ({
    uri: `${API_BASE}/api/v1/teacher/homeworks/${homeworkId}/members/${memberId}/writing/photos/${photoId}`,
    headers: authHeaders(),
  }),
};
