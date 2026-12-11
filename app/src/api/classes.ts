/**
 * 学生侧班级 API：班级列表、加入预览与加入。
 */
import { request } from './client';
import type { ClassSummary, JoinClassRequest, JoinClassResult, JoinPreview } from './types';

export const classesApi = {
  /** 我已加入的班级。 */
  list: () => request<ClassSummary[]>('/api/v1/classes'),

  /** 按邀请码预览班级与可认领占位姓名。 */
  preview: (inviteCode: string) =>
    request<JoinPreview>('/api/v1/classes/join/preview', { query: { inviteCode } }),

  /** 凭邀请码加入班级或认领占位姓名。 */
  join: (body: JoinClassRequest) =>
    request<JoinClassResult>('/api/v1/classes/join', { method: 'POST', body }),
};
