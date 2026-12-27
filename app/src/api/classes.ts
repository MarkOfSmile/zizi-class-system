/**
 * 学生侧班级 API：班级列表、加入预览与加入、搜索班级与入班申请。
 */
import { request } from './client';
import type {
  ClassSearchItem,
  ClassSummary,
  JoinApplyRequest,
  JoinClassRequest,
  JoinClassResult,
  ClassTextbook,
  JoinPreview,
  JoinRequest,
} from './types';

export const classesApi = {
  /** 我已加入的班级。 */
  list: () => request<ClassSummary[]>('/api/v1/classes'),

  /** 按邀请码预览班级与可认领占位姓名。 */
  preview: (inviteCode: string) =>
    request<JoinPreview>('/api/v1/classes/join/preview', { query: { inviteCode } }),

  /** 凭邀请码加入班级或认领占位姓名。 */
  join: (body: JoinClassRequest) =>
    request<JoinClassResult>('/api/v1/classes/join', { method: 'POST', body }),

  /** 按班级名称关键字搜索班级。 */
  search: (keyword: string) =>
    request<ClassSearchItem[]>('/api/v1/classes/search', { query: { keyword } }),

  /** 当前学生待审批的入班申请。 */
  myJoinRequests: () => request<JoinRequest[]>('/api/v1/classes/join/requests'),

  /** 提交入班申请，等待老师同意。 */
  apply: (body: JoinApplyRequest) =>
    request<JoinRequest>('/api/v1/classes/join/apply', { method: 'POST', body }),

  /** 当前学生已加入班级导入的课本列表。 */
  textbooks: (grade?: number) =>
    request<ClassTextbook[]>('/api/v1/classes/textbooks', { query: { grade } }),
};
