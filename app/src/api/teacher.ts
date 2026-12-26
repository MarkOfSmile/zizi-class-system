/**
 * 老师班级、作业与周汇总 API。
 */
import { request, requestPage } from './client';
import type {
  AddMemberByPhoneResult,
  AssignmentEdit,
  AssignmentLesson,
  AssignmentOther,
  AssignmentRecording,
  AssignmentStudentList,
  ClassAssignmentSummary,
  ClassDetail,
  ClassMember,
  ClassSummary,
  AssignmentLessonSummary,
  JoinRequest,
  MemberAssignmentStatus,
  OtherReport,
  PublishAssignmentRequest,
  SummaryStudentDetail,
  TeacherAssignmentStudent,
  UpdateAssignmentRequest,
  WeeklySummary,
} from './types';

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

    approveJoinRequest: (classId: string, requestId: string) =>
      request<JoinRequest>(
        `/api/v1/teacher/classes/${classId}/join-requests/${requestId}/approve`,
        { method: 'POST' },
      ),

    rejectJoinRequest: (classId: string, requestId: string) =>
      request<JoinRequest>(
        `/api/v1/teacher/classes/${classId}/join-requests/${requestId}/reject`,
        { method: 'POST' },
      ),
  },

  members: {
    add: (classId: string, displayName: string) =>
      request<ClassMember>(`/api/v1/teacher/classes/${classId}/members`, {
        method: 'POST',
        body: { displayName },
      }),

    addByPhone: (classId: string, phone: string, displayName?: string) =>
      request<AddMemberByPhoneResult>(`/api/v1/teacher/classes/${classId}/members/by-phone`, {
        method: 'POST',
        body: { phone, displayName },
      }),

    rename: (classId: string, memberId: string, displayName: string) =>
      request<ClassMember>(`/api/v1/teacher/classes/${classId}/members/${memberId}`, {
        method: 'PUT',
        body: { displayName },
      }),

    remove: (classId: string, memberId: string) =>
      request<void>(`/api/v1/teacher/classes/${classId}/members/${memberId}`, { method: 'DELETE' }),
  },

  teachers: {
    remove: (classId: string, userId: string) =>
      request<void>(`/api/v1/teacher/classes/${classId}/teachers/${userId}`, { method: 'DELETE' }),
  },

  /** 班级作业（REQ-004）：发布/修改、按班级查看进度、报告改分与其它批改。 */
  assignments: {
    /** 可布置作业的课文列表。 */
    lessons: () => request<AssignmentLessonSummary[]>('/api/v1/teacher/homeworks/lessons'),

    /** 课文页/块内容，供发布页选读/选背。 */
    lessonContent: (lessonId: string) =>
      request<AssignmentLesson>(`/api/v1/teacher/homeworks/lessons/${lessonId}`),

    publish: (body: PublishAssignmentRequest) =>
      request<AssignmentEdit>('/api/v1/teacher/homeworks', { method: 'POST', body }),

    update: (assignmentId: string, body: UpdateAssignmentRequest) =>
      request<AssignmentEdit>(`/api/v1/teacher/homeworks/${assignmentId}`, {
        method: 'PUT',
        body,
      }),

    editDetail: (assignmentId: string) =>
      request<AssignmentEdit>(`/api/v1/teacher/homeworks/${assignmentId}`),

    listByClass: (classId: string) =>
      request<ClassAssignmentSummary[]>(
        `/api/v1/teacher/classes/${classId}/assignments`,
      ),

    students: (classId: string, assignmentId: string) =>
      request<AssignmentStudentList>(
        `/api/v1/teacher/classes/${classId}/assignments/${assignmentId}/students`,
      ),

    studentDetail: (classId: string, assignmentId: string, userId: string) =>
      request<TeacherAssignmentStudent>(
        `/api/v1/teacher/classes/${classId}/assignments/${assignmentId}/students/${userId}`,
      ),

    updateScore: (classId: string, assignmentId: string, recordingId: string, score: number) =>
      request<AssignmentRecording>(
        `/api/v1/teacher/classes/${classId}/assignments/${assignmentId}/recordings/${recordingId}/score`,
        { method: 'PUT', body: { score } },
      ),

    gradeOther: (
      classId: string,
      assignmentId: string,
      userId: string,
      passed: boolean,
      score: number,
    ) =>
      request<AssignmentOther>(
        `/api/v1/teacher/classes/${classId}/assignments/${assignmentId}/students/${userId}/other/grade`,
        { method: 'PUT', body: { passed, score } },
      ),

    otherReport: (classId: string, assignmentId: string, tags?: string[]) =>
      request<OtherReport>(
        `/api/v1/teacher/classes/${classId}/assignments/${assignmentId}/other-report`,
        { query: { tags: tags?.join(',') } },
      ),

    memberAssignments: (classId: string, memberId: string) =>
      request<MemberAssignmentStatus[]>(
        `/api/v1/teacher/classes/${classId}/members/${memberId}/assignments`,
      ),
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
};
